package com.trickfire.playtime;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(PlaytimeMod.ID)
public final class PlaytimeMod {

	public static final String ID = "tfc_playtime";

	public PlaytimeMod(ModContainer container) {
		container.registerConfig(ModConfig.Type.COMMON, PlaytimeConfig.SPEC);
	}
}
