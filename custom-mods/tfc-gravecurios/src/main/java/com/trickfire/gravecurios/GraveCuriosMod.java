package com.trickfire.gravecurios;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(GraveCuriosMod.ID)
public final class GraveCuriosMod {

	public static final String ID = "tfc_gravecurios";
	public static final Logger LOG = LoggerFactory.getLogger("Grave Curios");

	public GraveCuriosMod() {
		NeoForge.EVENT_BUS.register(DeathHandler.class);
	}
}
