package com.trickfire.panorama;

import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;
import static com.mojang.brigadier.arguments.IntegerArgumentType.integer;
import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.string;

import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

@EventBusSubscriber(modid = PanoramaMod.ID, value = Dist.CLIENT)
public final class PanoramaCommand {

	private PanoramaCommand() {
	}

	@SubscribeEvent
	static void register(RegisterClientCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("panorama")
				.executes(ctx -> PanoramaCapture.schedule(
						ctx.getSource(), null, PanoramaCapture.DEFAULT_SIZE, PanoramaCapture.DEFAULT_FRAMES))
				.then(Commands.argument("name", string())
						.executes(ctx -> named(ctx, PanoramaCapture.DEFAULT_SIZE, PanoramaCapture.DEFAULT_FRAMES))
						.then(Commands.argument("size", integer(16, 4096))
								.executes(ctx -> named(ctx, getInteger(ctx, "size"), PanoramaCapture.DEFAULT_FRAMES))
								.then(Commands.argument("frames", integer(1, 64))
										.executes(ctx -> named(ctx, getInteger(ctx, "size"), getInteger(ctx, "frames")))))));
	}

	private static int named(CommandContext<CommandSourceStack> ctx, int size, int frames) {
		return PanoramaCapture.schedule(ctx.getSource(), getString(ctx, "name"), size, frames);
	}
}
