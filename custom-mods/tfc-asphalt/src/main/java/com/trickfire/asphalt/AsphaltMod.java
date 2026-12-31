package com.trickfire.asphalt;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(AsphaltMod.ID)
public final class AsphaltMod {

	public static final String ID = "tfc_asphalt";

	public AsphaltMod(IEventBus modBus) {
		AsphaltBlocks.register(modBus);
	}
}
