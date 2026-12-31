package com.trickfire.armorhide.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.trickfire.armorhide.HideSettings;
import com.trickfire.armorhide.net.AhPayloads;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Your own settings, plus whatever the server has relayed about everyone else.
 *
 * <p>Looking a player up has one rule worth stating plainly: a player whose
 * settings never arrived is drawn by <em>your</em> settings. That covers
 * everyone without the mod, and it covers every player when the server does not
 * have it either, so the mod is useful on a vanilla server without anyone else
 * needing anything.
 */
public final class ClientSettings {

	private static final Logger LOGGER = LoggerFactory.getLogger("tfc-armorhide");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("tfc-armorhide.json");

	private static final Map<UUID, HideSettings> RELAYED = new ConcurrentHashMap<>();

	private static HideSettings mine = HideSettings.DEFAULT;

	private ClientSettings() {
	}

	public static HideSettings mine() {
		return mine;
	}

	/** Applies a change from the settings screen: saved to disk and sent on. */
	public static void setMine(HideSettings settings) {
		if (settings.equals(mine)) {
			return;
		}
		mine = settings;
		save();
		sendMine();
	}

	/**
	 * How the given player should be drawn. Yourself and anyone the server has
	 * not told us about both resolve to your own settings.
	 */
	public static HideSettings forPlayer(Entity entity) {
		if (!(entity instanceof Player player)) {
			return HideSettings.ALL_SHOWN;
		}

		Player self = Minecraft.getInstance().player;
		if (self != null && player.getUUID().equals(self.getUUID())) {
			return mine;
		}

		HideSettings relayed = RELAYED.get(player.getUUID());
		return relayed != null ? relayed : mine;
	}

	public static void acceptRelay(AhPayloads.Everyone payload) {
		Minecraft.getInstance().execute(() -> {
			if (payload.full()) {
				RELAYED.clear();
			}
			RELAYED.putAll(payload.settings());
		});
	}

	public static void forget(UUID player) {
		Minecraft.getInstance().execute(() -> RELAYED.remove(player));
	}

	public static void clearRelayed() {
		RELAYED.clear();
	}

	/** Sent on join, and again whenever the screen changes something. */
	public static void sendMine() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getConnection() == null) {
			return;
		}
		if (!NetworkRegistry.hasChannel(minecraft.getConnection(), AhPayloads.MySettings.TYPE.id())) {
			return;
		}
		PacketDistributor.sendToServer(new AhPayloads.MySettings(mine));
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			save();
			return;
		}

		try (Reader reader = Files.newBufferedReader(FILE)) {
			JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
			mine = new HideSettings(
					bool(json, "helmet", HideSettings.DEFAULT.helmet()),
					bool(json, "chestplate", HideSettings.DEFAULT.chestplate()),
					bool(json, "leggings", HideSettings.DEFAULT.leggings()),
					bool(json, "boots", HideSettings.DEFAULT.boots()),
					bool(json, "elytra", HideSettings.DEFAULT.elytra()));
		} catch (IOException | RuntimeException e) {
			LOGGER.warn("Could not read {}, falling back to the defaults", FILE, e);
			mine = HideSettings.DEFAULT;
		}
	}

	private static boolean bool(JsonObject json, String key, boolean fallback) {
		return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsBoolean() : fallback;
	}

	private static void save() {
		JsonObject json = new JsonObject();
		json.addProperty("helmet", mine.helmet());
		json.addProperty("chestplate", mine.chestplate());
		json.addProperty("leggings", mine.leggings());
		json.addProperty("boots", mine.boots());
		json.addProperty("elytra", mine.elytra());

		try {
			Files.createDirectories(FILE.getParent());
			try (Writer writer = Files.newBufferedWriter(FILE)) {
				GSON.toJson(json, writer);
			}
		} catch (IOException e) {
			LOGGER.warn("Could not write {}", FILE, e);
		}
	}
}
