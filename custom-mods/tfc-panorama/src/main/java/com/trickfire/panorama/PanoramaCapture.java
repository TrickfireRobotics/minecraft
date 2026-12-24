package com.trickfire.panorama;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.annotation.Nullable;

import org.slf4j.Logger;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = PanoramaMod.ID, value = Dist.CLIENT)
final class PanoramaCapture {

	static final int DEFAULT_SIZE = 1024;
	static final int DEFAULT_FRAMES = 8;

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int FACES = 6;
	private static final int MAX_NAME_LENGTH = 64;
	private static final long WORLD_WAIT_NANOS = TimeUnit.SECONDS.toNanos(15L);
	private static final int SETTLE_TICKS = 20;

	@Nullable
	private static Job pending;

	private PanoramaCapture() {
	}

	private static final class Job {

		private final String name;
		private final int faceSize;
		private final int frames;
		private final long deadline;

		private int loadedChunks = -1;
		private int quietTicks;

		private Job(String name, int faceSize, int frames, long deadline) {
			this.name = name;
			this.faceSize = faceSize;
			this.frames = frames;
			this.deadline = deadline;
		}

		/**
		 * True once the world has stopped loading: nothing left in the section queue and
		 * no new chunks for a second. Sodium does its own section building and leaves
		 * vanilla's queue empty, so the chunk count is what carries the check there.
		 */
		private boolean settled(Minecraft mc) {
			int loaded = mc.level.getChunkSource().getLoadedChunksCount();
			boolean quiet = loaded == this.loadedChunks && mc.levelRenderer.hasRenderedAllSections();
			this.loadedChunks = loaded;
			this.quietTicks = quiet ? this.quietTicks + 1 : 0;
			return this.quietTicks >= SETTLE_TICKS;
		}
	}

	static int schedule(CommandSourceStack source, @Nullable String requestedName, int size, int frames) {
		Minecraft mc = Minecraft.getInstance();

		if (mc.player == null || mc.level == null) {
			source.sendFailure(Component.literal("You have to be in a world to capture a panorama."));
			return 0;
		}

		if (pending != null) {
			source.sendFailure(Component.literal("A panorama is already on the way."));
			return 0;
		}

		String name = fileName(requestedName);
		if (name.isEmpty()) {
			source.sendFailure(Component.literal("That name has no characters I can put in a file name."));
			return 0;
		}

		Path zip = mc.getResourcePackDirectory().resolve(name + ".zip");
		if (Files.exists(zip)) {
			source.sendFailure(Component.literal("resourcepacks/" + name + ".zip already exists, pick another name."));
			return 0;
		}

		int faceSize = Math.min(size, RenderSystem.maxSupportedTextureSize());
		pending = new Job(name, faceSize, frames, System.nanoTime() + WORLD_WAIT_NANOS);

		source.sendSuccess(() -> Component.literal("Waiting for the world to settle, then capturing a " + faceSize
				+ "px panorama at " + frames + " frames a face. The game will hang for a moment."), false);

		return 1;
	}

	@SubscribeEvent
	static void onClientTick(ClientTickEvent.Post event) {
		Job job = pending;
		if (job == null) {
			return;
		}

		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			pending = null;
			return;
		}

		boolean settled = job.settled(mc);
		if (!settled && System.nanoTime() < job.deadline) {
			return;
		}

		pending = null;

		if (!settled) {
			tell(Component.literal("The world is still loading, capturing anyway.").withStyle(ChatFormatting.YELLOW));
		}

		capture(job);
	}

	private static void capture(Job job) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			return;
		}

		Window window = mc.getWindow();
		RenderTarget main = mc.getMainRenderTarget();

		String description = describe(player);
		List<NativeImage> faces = new ArrayList<>(FACES);

		int windowWidth = window.getWidth();
		int windowHeight = window.getHeight();
		int mainWidth = main.width;
		int mainHeight = main.height;
		float xRot = player.getXRot();
		float yRot = player.getYRot();
		float xRotO = player.xRotO;
		float yRotO = player.yRotO;

		mc.gameRenderer.setRenderBlockOutline(false);

		try {
			mc.gameRenderer.setPanoramicMode(true);
			mc.levelRenderer.graphicsChanged();
			resize(mc, job.faceSize, job.faceSize, job.faceSize, job.faceSize);

			for (int face = 0; face < FACES; face++) {
				aim(player, yRot, face);
				player.yRotO = player.getYRot();
				player.xRotO = player.getXRot();

				// redraw the same view a few times so anything temporal (TAA, SSAO and
				// reflection history, shadow fades) settles after the 90 degree turn
				for (int frame = 0; frame < job.frames; frame++) {
					main.bindWrite(true);
					mc.gameRenderer.renderLevel(DeltaTracker.ONE);
				}

				faces.add(Screenshot.takeScreenshot(main));
			}
		} catch (Throwable t) {
			LOGGER.error("Panorama capture failed", t);
			faces.forEach(NativeImage::close);
			faces.clear();
			tell(Component.literal("Panorama capture failed, see the log.").withStyle(ChatFormatting.RED));
		} finally {
			player.setXRot(xRot);
			player.setYRot(yRot);
			player.xRotO = xRotO;
			player.yRotO = yRotO;
			mc.gameRenderer.setRenderBlockOutline(true);
			resize(mc, windowWidth, windowHeight, mainWidth, mainHeight);
			mc.gameRenderer.setPanoramicMode(false);
			mc.levelRenderer.graphicsChanged();
			main.bindWrite(true);
		}

		if (faces.size() == FACES) {
			Util.ioPool().execute(() -> writePack(job.name, description, faces));
		}
	}

	/**
	 * The whole level pipeline, Iris included, renders into the main render target and
	 * sizes itself from it, so the capture resizes that instead of rendering into a
	 * framebuffer of its own. A shader pack's final pass binds the main target by hand,
	 * which is why a private framebuffer comes back black.
	 */
	private static void resize(Minecraft mc, int windowWidth, int windowHeight, int mainWidth, int mainHeight) {
		mc.getWindow().setWidth(windowWidth);
		mc.getWindow().setHeight(windowHeight);
		mc.getMainRenderTarget().resize(mainWidth, mainHeight, Minecraft.ON_OSX);
		mc.gameRenderer.resize(mainWidth, mainHeight);
	}

	private static void aim(LocalPlayer player, float yRot, int face) {
		switch (face) {
			case 0 -> {
				player.setYRot(yRot);
				player.setXRot(0.0F);
			}
			case 1 -> {
				player.setYRot((yRot + 90.0F) % 360.0F);
				player.setXRot(0.0F);
			}
			case 2 -> {
				player.setYRot((yRot + 180.0F) % 360.0F);
				player.setXRot(0.0F);
			}
			case 3 -> {
				player.setYRot((yRot - 90.0F) % 360.0F);
				player.setXRot(0.0F);
			}
			case 4 -> {
				player.setYRot(yRot);
				player.setXRot(-90.0F);
			}
			default -> {
				player.setYRot(yRot);
				player.setXRot(90.0F);
			}
		}
	}

	private static void writePack(String name, String description, List<NativeImage> faces) {
		Minecraft mc = Minecraft.getInstance();
		try {
			Path zip = PackWriter.write(mc.getResourcePackDirectory(), name, description, faces);
			tell(Component.literal("Panorama saved to resourcepacks/")
					.append(Component.literal(zip.getFileName().toString())
							.withStyle(style -> style
									.withUnderlined(true)
									.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, zip.toAbsolutePath().toString())))));
		} catch (IOException e) {
			LOGGER.error("Could not write panorama pack", e);
			tell(Component.literal("Could not write the pack: " + e.getMessage()).withStyle(ChatFormatting.RED));
		} finally {
			faces.forEach(NativeImage::close);
		}
	}

	private static String describe(LocalPlayer player) {
		BlockPos pos = player.blockPosition();
		return "Panorama from %s at %d %d %d".formatted(
				player.level().dimension().location(), pos.getX(), pos.getY(), pos.getZ());
	}

	private static String fileName(@Nullable String requestedName) {
		if (requestedName == null) {
			return "panorama-" + Util.getFilenameFormattedDateTime();
		}

		String name = requestedName.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9._-]+", "-")
				.replaceAll("^[.-]+|[.-]+$", "");

		return name.length() > MAX_NAME_LENGTH ? name.substring(0, MAX_NAME_LENGTH) : name;
	}

	private static void tell(Component message) {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> mc.gui.getChat().addMessage(message));
	}
}
