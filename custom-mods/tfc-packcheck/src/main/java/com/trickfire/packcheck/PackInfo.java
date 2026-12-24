package com.trickfire.packcheck;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.fml.loading.FMLPaths;

/**
 * What the pack says about itself, read from config/packcheck.toml. Release
 * tooling writes that file and ships it as a hard override, so it arrives with
 * every install and every server build.
 */
record PackInfo(String name, @Nullable Version version, @Nullable String repo) {

	static final String FILE_NAME = "packcheck.toml";

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Pattern ENTRY = Pattern.compile("\\s*([a-z_]+)\\s*=\\s*\"([^\"]*)\"\\s*");
	private static final PackInfo MISSING = new PackInfo("this modpack", null, null);

	@Nullable
	private static PackInfo cached;

	static synchronized PackInfo local() {
		if (cached == null) {
			cached = read(FMLPaths.CONFIGDIR.get().resolve(FILE_NAME));
		}
		return cached;
	}

	private static PackInfo read(Path path) {
		if (!Files.isRegularFile(path)) {
			LOGGER.warn("No config/{}, treating this as a development instance and skipping all version checks", FILE_NAME);
			return MISSING;
		}

		Map<String, String> values = new HashMap<>();
		try {
			for (String line : Files.readAllLines(path)) {
				Matcher matcher = ENTRY.matcher(line);
				if (matcher.matches()) {
					values.put(matcher.group(1), matcher.group(2));
				}
			}
		} catch (IOException e) {
			LOGGER.warn("Could not read config/{}, skipping all version checks", FILE_NAME, e);
			return MISSING;
		}

		String rawVersion = values.get("version");
		Version version = Version.parse(rawVersion);
		if (version == null) {
			LOGGER.warn("config/{} has version \"{}\", which is not an X.Y.Z, skipping all version checks", FILE_NAME, rawVersion);
		}

		String repo = values.get("repo");
		return new PackInfo(
				values.getOrDefault("name", "this modpack"),
				version,
				repo == null || repo.isBlank() ? null : repo);
	}

	/** Where people go to get a newer pack. */
	@Nullable
	String downloadUrl() {
		return repo == null ? null : "https://github.com/" + repo + "/releases/latest";
	}
}
