package com.trickfire.foliage;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.fml.common.Mod;

@Mod(FoliageMod.ID)
public final class FoliageMod {

	public static final String ID = "tfc_foliage";

	static final Logger LOGGER = LogUtils.getLogger();

	public FoliageMod() {
		LOGGER.info("Foliage ready with {} presets", Presets.all().size());
	}
}
