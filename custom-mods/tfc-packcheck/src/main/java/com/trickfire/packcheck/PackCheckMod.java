package com.trickfire.packcheck;

import net.neoforged.fml.common.Mod;

@Mod(PackCheckMod.ID)
public final class PackCheckMod {

	public static final String ID = "tfc_packcheck";

	public PackCheckMod() {
		UpdateCheck.start();
	}
}
