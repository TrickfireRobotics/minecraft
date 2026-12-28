package com.trickfire.foliage;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the layer tables that gen-presets.py wrote into the jar. */
final class Presets {

	private static final String RESOURCE = "/tfc_foliage/presets.json";

	private static final Map<String, Preset> BY_ID = load();

	private Presets() {
	}

	static Map<String, Preset> all() {
		return BY_ID;
	}

	static Preset get(String id) {
		return BY_ID.get(id);
	}

	private static Map<String, Preset> load() {
		try (InputStream in = Presets.class.getResourceAsStream(RESOURCE)) {
			if (in == null) {
				FoliageMod.LOGGER.error("{} is missing from the jar, /foliage preset will have nothing to offer",
						RESOURCE);
				return Map.of();
			}

			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
					.getAsJsonObject();
			Map<String, Preset> out = new TreeMap<>();

			for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("presets").entrySet()) {
				JsonObject body = entry.getValue().getAsJsonObject();
				List<Preset.Layer> layers = new ArrayList<>();

				for (JsonElement raw : body.getAsJsonArray("layers")) {
					JsonObject layer = raw.getAsJsonObject();
					Preset.Noise noise = null;

					if (layer.has("noise")) {
						JsonObject source = layer.getAsJsonObject("noise");
						noise = new Preset.Noise(source.get("ratio").getAsDouble(),
								source.get("factor").getAsDouble(), source.get("offset").getAsDouble());
					}

					layers.add(new Preset.Layer(layer.get("feature").getAsString(),
							layer.get("share").getAsDouble(), noise,
							layer.has("tree") && layer.get("tree").getAsBoolean()));
				}

				out.put(entry.getKey(), new Preset(entry.getKey(), body.get("name").getAsString(),
						body.has("biome") ? body.get("biome").getAsString() : null, List.copyOf(layers)));
			}

			return Collections.unmodifiableMap(out);
		} catch (IOException | RuntimeException e) {
			FoliageMod.LOGGER.error("Could not read {}", RESOURCE, e);
			return Map.of();
		}
	}
}
