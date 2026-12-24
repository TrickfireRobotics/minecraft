package com.trickfire.panorama;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.DetectedVersion;
import net.minecraft.server.packs.PackType;

final class PackWriter {

	private static final String PANORAMA_DIR = "assets/minecraft/textures/gui/title/background/";
	private static final int ICON_SIZE = 128;

	private PackWriter() {
	}

	static Path write(Path directory, String packName, String description, List<NativeImage> faces) throws IOException {
		Files.createDirectories(directory);
		Path zip = directory.resolve(packName + ".zip");

		if (Files.exists(zip)) {
			throw new IOException("resourcepacks/" + packName + ".zip already exists");
		}

		try (OutputStream out = Files.newOutputStream(zip);
				ZipOutputStream zos = new ZipOutputStream(out)) {
			put(zos, "pack.mcmeta", mcmeta(description).getBytes(StandardCharsets.UTF_8));
			for (int face = 0; face < faces.size(); face++) {
				put(zos, PANORAMA_DIR + "panorama_" + face + ".png", faces.get(face).asByteArray());
			}
			put(zos, "pack.png", icon(faces.get(0)));
		} catch (Throwable t) {
			Files.deleteIfExists(zip);
			throw t;
		}

		return zip;
	}

	private static void put(ZipOutputStream zos, String path, byte[] bytes) throws IOException {
		zos.putNextEntry(new ZipEntry(path));
		zos.write(bytes);
		zos.closeEntry();
	}

	private static String mcmeta(String description) {
		JsonObject pack = new JsonObject();
		pack.addProperty("pack_format", DetectedVersion.BUILT_IN.getPackVersion(PackType.CLIENT_RESOURCES));
		pack.addProperty("description", description);

		JsonObject root = new JsonObject();
		root.add("pack", pack);
		return root.toString();
	}

	private static byte[] icon(NativeImage face) throws IOException {
		try (NativeImage scaled = new NativeImage(ICON_SIZE, ICON_SIZE, false)) {
			face.resizeSubRectTo(0, 0, face.getWidth(), face.getHeight(), scaled);
			return scaled.asByteArray();
		}
	}
}
