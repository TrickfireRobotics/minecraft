package com.trickfire.armorhide.client.gui;

import com.trickfire.armorhide.HideSettings;
import com.trickfire.armorhide.client.ClientSettings;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * The five toggles, with a live preview of your own player beside them.
 *
 * <p>The preview is the real local player entity drawn through the normal
 * renderer, not a mock-up, so it is going through the same layers and the same
 * mixins as the body everyone else sees. Flipping a toggle shows up in it
 * immediately, and whatever you have equipped is what you are looking at.
 */
public final class ArmorHideScreen extends Screen {

	private static final Component TITLE = Component.translatable("tfc_armorhide.screen.title");
	private static final Component NO_PLAYER = Component.translatable("tfc_armorhide.screen.no_player");
	private static final Component SHOWN = Component.translatable("tfc_armorhide.state.shown");
	private static final Component HIDDEN = Component.translatable("tfc_armorhide.state.hidden");

	private static final int PANEL_WIDTH = 160;
	private static final int ROW_HEIGHT = 24;
	private static final int PREVIEW_WIDTH = 100;
	private static final int PREVIEW_HEIGHT = 140;
	private static final int GAP = 20;

	private final Screen lastScreen;

	private int previewLeft;
	private int previewTop;

	public ArmorHideScreen(Screen lastScreen) {
		super(TITLE);
		this.lastScreen = lastScreen;
	}

	@Override
	protected void init() {
		int blockWidth = PREVIEW_WIDTH + GAP + PANEL_WIDTH;
		int blockLeft = (this.width - blockWidth) / 2;
		int blockTop = Math.max(40, (this.height - PREVIEW_HEIGHT) / 2 - 10);

		this.previewLeft = blockLeft;
		this.previewTop = blockTop;

		int panelLeft = blockLeft + PREVIEW_WIDTH + GAP;
		int y = blockTop;

		addToggle(panelLeft, y, "helmet", HideSettings::helmet,
				shown -> ClientSettings.setMine(ClientSettings.mine().with(EquipmentSlot.HEAD, shown)));
		y += ROW_HEIGHT;
		addToggle(panelLeft, y, "chestplate", HideSettings::chestplate,
				shown -> ClientSettings.setMine(ClientSettings.mine().with(EquipmentSlot.CHEST, shown)));
		y += ROW_HEIGHT;
		addToggle(panelLeft, y, "leggings", HideSettings::leggings,
				shown -> ClientSettings.setMine(ClientSettings.mine().with(EquipmentSlot.LEGS, shown)));
		y += ROW_HEIGHT;
		addToggle(panelLeft, y, "boots", HideSettings::boots,
				shown -> ClientSettings.setMine(ClientSettings.mine().with(EquipmentSlot.FEET, shown)));
		y += ROW_HEIGHT;
		addToggle(panelLeft, y, "elytra", HideSettings::elytra,
				shown -> ClientSettings.setMine(ClientSettings.mine().withElytra(shown)));

		this.addRenderableWidget(
				Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
						.bounds((this.width - 200) / 2, Math.min(this.height - 30, blockTop + PREVIEW_HEIGHT + 20), 200, 20)
						.build());
	}

	private void addToggle(int x, int y, String key, Reader reader, Writer writer) {
		this.addRenderableWidget(
				CycleButton.<Boolean>builder(shown -> shown ? SHOWN : HIDDEN)
						.withValues(true, false)
						.withInitialValue(reader.read(ClientSettings.mine()))
						.withTooltip(shown -> Tooltip.create(Component.translatable("tfc_armorhide.slot." + key + ".tooltip")))
						.create(x, y, PANEL_WIDTH, 20, Component.translatable("tfc_armorhide.slot." + key),
								(button, shown) -> writer.write(shown)));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);

		LocalPlayer player = this.minecraft == null ? null : this.minecraft.player;
		if (player == null) {
			graphics.drawCenteredString(this.font, NO_PLAYER, this.previewLeft + PREVIEW_WIDTH / 2,
					this.previewTop + PREVIEW_HEIGHT / 2, 0xA0A0A0);
			return;
		}

		int right = this.previewLeft + PREVIEW_WIDTH;
		int bottom = this.previewTop + PREVIEW_HEIGHT;
		graphics.fill(this.previewLeft, this.previewTop, right, bottom, 0x40000000);

		// Scaled so a full player fits the box with a little room, and turned to
		// follow the pointer so the back can be checked as easily as the front.
		InventoryScreen.renderEntityInInventoryFollowsMouse(
				graphics,
				this.previewLeft, this.previewTop, right, bottom,
				PREVIEW_HEIGHT / 2 - 10,
				0.0625F,
				mouseX, mouseY,
				player);
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.setScreen(this.lastScreen);
		}
	}

	@FunctionalInterface
	private interface Reader {
		boolean read(HideSettings settings);
	}

	@FunctionalInterface
	private interface Writer {
		void write(boolean shown);
	}
}
