package com.trickfire.playtime;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Lives in config/tfc_playtime-common.toml. Common rather than server config so
 * it sits with the rest of the pack's configs instead of inside the world, and
 * so the pack can ship a default for it.
 */
public final class PlaytimeConfig {

	public static final ModConfigSpec SPEC;

	public static final ModConfigSpec.IntValue AFK_MINUTES;
	public static final ModConfigSpec.IntValue EXPORT_INTERVAL_SECONDS;
	public static final ModConfigSpec.BooleanValue TAB_TAG;
	public static final ModConfigSpec.ConfigValue<String> TAB_TAG_TEXT;

	static {
		ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

		builder.comment("How long a player can go without looking around or touching anything",
				"before their playtime stops accruing.").push("afk");
		AFK_MINUTES = builder.defineInRange("minutes", 15, 1, 1440);
		TAB_TAG = builder.comment("Grey out an AFK player's name in the player list and tag it.").define("tabTag", true);
		TAB_TAG_TEXT = builder.comment("Appended after the greyed name. Only shows in the player list.")
				.define("tabTagText", " [AFK]");
		builder.pop();

		builder.comment("The world/data/tfc_playtime.json file other tools read.").push("export");
		EXPORT_INTERVAL_SECONDS = builder.defineInRange("intervalSeconds", 30, 5, 3600);
		builder.pop();

		SPEC = builder.build();
	}

	private PlaytimeConfig() {
	}
}
