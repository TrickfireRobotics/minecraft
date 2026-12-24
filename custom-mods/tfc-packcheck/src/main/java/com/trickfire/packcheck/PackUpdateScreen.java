package com.trickfire.packcheck;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Said once on launch, with the only two buttons that matter. */
final class PackUpdateScreen extends Screen {

	private static final int BUTTON_WIDTH = 150;
	private static final int BUTTON_HEIGHT = 20;
	private static final int GAP = 4;
	private static final int MAX_TEXT_WIDTH = 400;

	private final Screen parent;
	private final PackInfo info;
	private final Version latest;
	private final List<FormattedCharSequence> body = new ArrayList<>();

	PackUpdateScreen(Screen parent, PackInfo info, Version latest) {
		super(Component.literal("Modpack update available"));
		this.parent = parent;
		this.info = info;
		this.latest = latest;
	}

	@Override
	protected void init() {
		body.clear();
		for (Component line : message()) {
			body.addAll(font.split(line, Math.min(width - 60, MAX_TEXT_WIDTH)));
		}

		String url = info.downloadUrl();
		int y = height / 2 + 30;

		if (url == null) {
			addRenderableWidget(Button.builder(Component.literal("Continue"), button -> onClose())
					.bounds((width - BUTTON_WIDTH) / 2, y, BUTTON_WIDTH, BUTTON_HEIGHT)
					.build());
			return;
		}

		addRenderableWidget(Button.builder(Component.literal("Get the update"), button -> openDownloads(url))
				.bounds(width / 2 - BUTTON_WIDTH - GAP, y, BUTTON_WIDTH, BUTTON_HEIGHT)
				.build());
		addRenderableWidget(Button.builder(Component.literal("Later"), button -> onClose())
				.bounds(width / 2 + GAP, y, BUTTON_WIDTH, BUTTON_HEIGHT)
				.build());
	}

	private void openDownloads(String url) {
		minecraft.setScreen(new ConfirmLinkScreen(opened -> {
			if (opened) {
				Util.getPlatform().openUri(url);
			}
			minecraft.setScreen(opened ? parent : this);
		}, url, true));
	}

	private List<Component> message() {
		Version local = info.version();
		List<Component> lines = new ArrayList<>();

		lines.add(Component.literal(info.name() + " " + latest + " is out, you are on " + local + "."));

		if (local != null && local.sameLine(latest)) {
			lines.add(Component.literal("Small update, you can still join the server without it.")
					.withStyle(ChatFormatting.GRAY));
		} else {
			lines.add(Component.literal("The server will turn you away until you update.")
					.withStyle(ChatFormatting.GRAY));
		}

		return lines;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);

		int y = height / 2 - 40;
		graphics.drawCenteredString(font, title, width / 2, y, 0xFFFFFF55);

		y += font.lineHeight * 2;
		for (FormattedCharSequence line : body) {
			graphics.drawCenteredString(font, line, width / 2, y, 0xFFFFFFFF);
			y += font.lineHeight + 2;
		}
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
