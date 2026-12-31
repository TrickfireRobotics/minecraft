package com.trickfire.packcheck;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import org.slf4j.Logger;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Resource pack changes the pack ships for a release, read from
 * config/azalea/options.json and keyed by the release each one belongs to.
 *
 * options.txt holds the enabled pack list next to every keybind and video
 * setting, so shipping that file to turn one pack on would take everyone's
 * settings with it. The changes are applied here instead, to the list that is
 * already there, and the releases already applied are remembered in
 * config/packcheck-applied.json. Someone updating from three releases back gets
 * everything they missed, and nobody gets the same change twice, so a pack they
 * turned back off stays off.
 */
@EventBusSubscriber(modid = PackCheckMod.ID, value = Dist.CLIENT)
final class PackOptions {

	static final String MANIFEST_FILE = "azalea/options.json";
	static final String STATE_FILE = "packcheck-applied.json";

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final String SECTION = "resourcepacks";
	private static final String VANILLA = "vanilla";

	private static boolean done;

	private PackOptions() {
	}

	@SubscribeEvent
	private static void onClientTick(ClientTickEvent.Post event) {
		if (done) {
			return;
		}

		// a screen with no overlay over it means startup is done. Before that the
		// pack list is still being put together, and a reload asked for under the
		// loading overlay is thrown away
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen == null || mc.getOverlay() != null) {
			return;
		}

		done = true;
		try {
			apply(mc);
		} catch (RuntimeException e) {
			LOGGER.warn("Could not apply the resource pack changes from config/{}", MANIFEST_FILE, e);
		}
	}

	private static void apply(Minecraft mc) {
		Path configDir = FMLPaths.CONFIGDIR.get();

		JsonObject manifest = readObject(configDir.resolve(MANIFEST_FILE), MANIFEST_FILE);
		if (manifest == null || !manifest.has(SECTION)) {
			return;
		}

		Path statePath = configDir.resolve(STATE_FILE);
		Set<String> applied = readApplied(statePath);
		List<String> fresh = new ArrayList<>();

		PackRepository repo = mc.getResourcePackRepository();
		repo.reload(); // a pack that arrived with the update is only in here after this

		List<String> before = List.copyOf(repo.getSelectedIds());
		List<String> selected = new ArrayList<>(before);

		for (JsonElement element : manifest.getAsJsonArray(SECTION)) {
			if (!element.isJsonObject()) {
				continue;
			}

			JsonObject entry = element.getAsJsonObject();
			String version = string(entry, "version");
			if (version == null || applied.contains(version)) {
				continue;
			}

			applyEntry(repo, selected, entry, version);
			fresh.add(version);
		}

		if (fresh.isEmpty()) {
			return;
		}

		if (!selected.equals(before)) {
			repo.setSelected(selected);
			// writes options.txt and reloads resources, and only if something moved
			mc.options.updateResourcePacks(repo);
		}

		applied.addAll(fresh);
		writeApplied(statePath, applied);
		LOGGER.info("Applied the resource pack changes from {}", String.join(", ", fresh));
	}

	/** Runs one release's changes against the list, in the order azalea wrote them. */
	private static void applyEntry(PackRepository repo, List<String> selected, JsonObject entry, String version) {
		for (String id : strings(entry, "disable")) {
			if (selected.remove(id)) {
				LOGGER.info("{} turns off {}", version, id);
			}
		}

		boolean top = !"bottom".equals(string(entry, "position"));
		for (String id : strings(entry, "enable")) {
			if (!repo.isAvailable(id)) {
				LOGGER.warn("{} wants {} on, but there is no such resource pack installed", version, id);
				continue;
			}

			selected.remove(id);
			if (top) {
				// the game stores the list lowest priority first, so the end of it is
				// the top of the pack screen, where this pack beats every other one
				selected.add(id);
			} else {
				// nothing can sit below vanilla assets, so bottom means just above them
				selected.add(selected.indexOf(VANILLA) + 1, id);
			}
			LOGGER.info("{} turns on {}", version, id);
		}
	}

	private static Set<String> readApplied(Path path) {
		Set<String> applied = new LinkedHashSet<>();
		JsonObject state = readObject(path, STATE_FILE);
		if (state != null) {
			applied.addAll(strings(state, SECTION));
		}
		return applied;
	}

	private static void writeApplied(Path path, Set<String> applied) {
		JsonArray versions = new JsonArray();
		applied.forEach(versions::add);

		JsonObject state = new JsonObject();
		state.add(SECTION, versions);

		try {
			Files.writeString(path, state + "\n");
		} catch (IOException e) {
			LOGGER.warn("Could not write config/{}, so these changes run again next launch", STATE_FILE, e);
		}
	}

	@Nullable
	private static JsonObject readObject(Path path, String name) {
		if (!Files.isRegularFile(path)) {
			return null;
		}

		try {
			JsonElement root = JsonParser.parseString(Files.readString(path));
			return root.isJsonObject() ? root.getAsJsonObject() : null;
		} catch (IOException | RuntimeException e) {
			LOGGER.warn("Could not read config/{}", name, e);
			return null;
		}
	}

	private static List<String> strings(JsonObject object, String key) {
		List<String> values = new ArrayList<>();
		JsonElement element = object.get(key);
		if (element != null && element.isJsonArray()) {
			for (JsonElement value : element.getAsJsonArray()) {
				if (value.isJsonPrimitive()) {
					values.add(value.getAsString());
				}
			}
		}
		return values;
	}

	@Nullable
	private static String string(JsonObject object, String key) {
		JsonElement element = object.get(key);
		return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
	}
}
