package com.trickfire.playtime;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import org.slf4j.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Every player's active playtime, kept in world/data/tfc_playtime.json.
 *
 * <p>The same file doubles as the snapshot the Discord bot and the dashboard
 * read, so it carries who is online and who is AFK alongside the totals. It is
 * only ever written from the server thread, and always through a temp file and
 * an atomic move, so a reader never sees it half-written.
 */
final class Ledger {

	static final int FORMAT_VERSION = 1;

	private static final String FILE_NAME = "tfc_playtime.json";
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Map<UUID, Entry> entries = new HashMap<>();
	private final Path file;

	private Ledger(Path file) {
		this.file = file;
	}

	/** Mutable row. {@code activeSeconds} is time spent not AFK, nothing else. */
	static final class Entry {
		String name;
		long activeSeconds;
		long lastSeen;

		Entry(String name, long activeSeconds, long lastSeen) {
			this.name = name;
			this.activeSeconds = activeSeconds;
			this.lastSeen = lastSeen;
		}
	}

	/**
	 * Reads the ledger for this world, seeding it from the vanilla play_time
	 * stats the first time the server runs with this mod so nobody's history
	 * starts at zero.
	 */
	static Ledger open(MinecraftServer server) {
		Path dataDir = server.getWorldPath(LevelResource.ROOT).resolve("data");
		Ledger ledger = new Ledger(dataDir.resolve(FILE_NAME));

		if (Files.isRegularFile(ledger.file)) {
			ledger.read();
		} else {
			ledger.seedFromVanillaStats(server);
		}

		return ledger;
	}

	Entry entry(UUID uuid, String name, long now) {
		Entry entry = entries.get(uuid);

		if (entry == null) {
			entry = new Entry(name, 0L, now);
			entries.put(uuid, entry);
		} else {
			entry.name = name;
		}

		return entry;
	}

	/** Case-insensitive name lookup, so /playtime works for offline players too. */
	@Nullable
	Entry byName(String name) {
		for (Entry entry : entries.values()) {
			if (entry.name.equalsIgnoreCase(name)) {
				return entry;
			}
		}
		return null;
	}

	List<String> names() {
		List<String> names = new ArrayList<>(entries.size());
		entries.values().forEach(entry -> names.add(entry.name));
		return names;
	}

	/** Highest active playtime first. */
	List<Entry> top(int limit) {
		List<Entry> rows = new ArrayList<>(entries.values());
		rows.sort(Comparator.comparingLong((Entry row) -> row.activeSeconds).reversed());
		return rows.subList(0, Math.min(limit, rows.size()));
	}

	private void read() {
		try (Reader reader = Files.newBufferedReader(file)) {
			JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();

			for (JsonElement element : root.getAsJsonArray("players")) {
				JsonObject player = element.getAsJsonObject();
				UUID uuid = UUID.fromString(player.get("uuid").getAsString());

				entries.put(uuid, new Entry(
						player.get("name").getAsString(),
						player.get("activeSeconds").getAsLong(),
						player.has("lastSeen") ? player.get("lastSeen").getAsLong() : 0L));
			}

			LOGGER.info("Loaded playtime for {} players", entries.size());
		} catch (Exception e) {
			LOGGER.error("Could not read {}, starting from an empty ledger. The old file is left alone.", file, e);
			entries.clear();
		}
	}

	/**
	 * One-off import of minecraft:play_time from world/stats. That stat counts
	 * AFK time too, so these starting totals are only as honest as the vanilla
	 * numbers were, but everything added from here on is active time.
	 */
	private void seedFromVanillaStats(MinecraftServer server) {
		Path statsDir = server.getWorldPath(LevelResource.PLAYER_STATS_DIR);
		if (!Files.isDirectory(statsDir)) {
			return;
		}

		long now = System.currentTimeMillis() / 1000L;
		int skipped = 0;

		try (DirectoryStream<Path> files = Files.newDirectoryStream(statsDir, "*.json")) {
			for (Path statsFile : files) {
				String stem = statsFile.getFileName().toString().replaceFirst("\\.json$", "");

				UUID uuid;
				try {
					uuid = UUID.fromString(stem);
				} catch (IllegalArgumentException e) {
					continue;
				}

				long seconds = readPlayTimeSeconds(statsFile);
				if (seconds <= 0) {
					continue;
				}

				// The username cache is also what keeps fake players out: nothing
				// that never authenticated with Mojang has an entry in it.
				String name = lookUpName(server, uuid);
				if (name == null) {
					skipped++;
					continue;
				}

				entries.put(uuid, new Entry(name, seconds, now));
			}
		} catch (IOException e) {
			LOGGER.error("Could not read {}, nobody's playtime was seeded", statsDir, e);
			return;
		}

		LOGGER.info("Seeded playtime for {} players from vanilla stats ({} skipped, no name on record)",
				entries.size(), skipped);
	}

	private static long readPlayTimeSeconds(Path statsFile) {
		try (Reader reader = Files.newBufferedReader(statsFile)) {
			JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
			JsonObject custom = root.getAsJsonObject("stats").getAsJsonObject("minecraft:custom");
			return custom.get("minecraft:play_time").getAsLong() / 20L;
		} catch (Exception e) {
			return 0L;
		}
	}

	@Nullable
	private static String lookUpName(MinecraftServer server, UUID uuid) {
		Optional<GameProfile> profile = server.getProfileCache() == null
				? Optional.empty()
				: server.getProfileCache().get(uuid);
		return profile.map(GameProfile::getName).orElse(null);
	}

	/** @param live what the tracker knows about the players currently connected */
	void write(Map<UUID, Snapshot> live) {
		List<Map.Entry<UUID, Entry>> rows = new ArrayList<>(entries.entrySet());
		rows.sort(Comparator.comparingLong((Map.Entry<UUID, Entry> row) -> row.getValue().activeSeconds).reversed());

		JsonArray players = new JsonArray();
		for (Map.Entry<UUID, Entry> row : rows) {
			Entry entry = row.getValue();
			Snapshot snapshot = live.get(row.getKey());

			JsonObject player = new JsonObject();
			player.addProperty("uuid", row.getKey().toString());
			player.addProperty("name", entry.name);
			player.addProperty("activeSeconds", entry.activeSeconds);
			player.addProperty("lastSeen", entry.lastSeen);
			player.addProperty("online", snapshot != null);
			player.addProperty("afk", snapshot != null && snapshot.afk());
			if (snapshot != null && snapshot.afk()) {
				player.addProperty("afkSince", snapshot.afkSince());
			}
			players.add(player);
		}

		JsonObject root = new JsonObject();
		root.addProperty("version", FORMAT_VERSION);
		root.addProperty("updatedAt", System.currentTimeMillis() / 1000L);
		root.addProperty("afkThresholdSeconds", PlaytimeConfig.AFK_MINUTES.get() * 60L);
		root.add("players", players);

		Path temp = file.resolveSibling(FILE_NAME + ".tmp");
		try {
			Files.createDirectories(file.getParent());

			try (Writer out = Files.newBufferedWriter(temp)) {
				GSON.toJson(root, out);
			}

			Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			LOGGER.error("Could not write {}", file, e);
		}
	}

	/** What the tracker holds for one connected player. */
	record Snapshot(boolean afk, long afkSince) {
	}
}
