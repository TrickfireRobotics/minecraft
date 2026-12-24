package com.trickfire.packcheck;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

import org.slf4j.Logger;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;

import net.minecraft.Util;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Looks up the newest release of the pack on GitHub, once per launch, off the
 * main thread. The pack's own releases are the only thing this asks about, so
 * a failure is never worth bothering anyone with.
 */
@EventBusSubscriber(modid = PackCheckMod.ID)
final class UpdateCheck {

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Duration TIMEOUT = Duration.ofSeconds(8L);

	private static volatile CompletableFuture<Version> latest = CompletableFuture.completedFuture(null);

	private UpdateCheck() {
	}

	static void start() {
		PackInfo info = PackInfo.local();
		String repo = info.repo();

		if (info.version() == null || repo == null) {
			return;
		}

		latest = CompletableFuture.supplyAsync(() -> fetch(repo), Util.ioPool());
	}

	/** The newest release, or null while the lookup is still out, failed, or found nothing newer. */
	@Nullable
	static Version newerThanLocal() {
		if (!latest.isDone() || latest.isCompletedExceptionally()) {
			return null;
		}

		Version local = PackInfo.local().version();
		Version remote = latest.getNow(null);

		return local != null && remote != null && remote.compareTo(local) > 0 ? remote : null;
	}

	@SubscribeEvent
	private static void onServerStarted(ServerStartedEvent event) {
		if (!event.getServer().isDedicatedServer()) {
			return;
		}

		PackInfo info = PackInfo.local();
		latest.thenAccept(remote -> {
			if (remote != null && info.version() != null && remote.compareTo(info.version()) > 0) {
				LOGGER.warn("{} {} is out, this server is on {}. Players who update will not be able to join until it does too.",
						info.name(), remote, info.version());
			}
		});
	}

	@Nullable
	private static Version fetch(String repo) {
		URI api = URI.create("https://api.github.com/repos/" + repo + "/releases/latest");

		try (HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build()) {
			HttpRequest request = HttpRequest.newBuilder(api)
					.header("Accept", "application/vnd.github+json")
					.header("User-Agent", PackCheckMod.ID)
					.timeout(TIMEOUT)
					.GET()
					.build();

			HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() != 200) {
				LOGGER.info("GitHub answered {} for {}, skipping the update check", response.statusCode(), api);
				return null;
			}

			String tag = JsonParser.parseString(response.body()).getAsJsonObject().get("tag_name").getAsString();
			return Version.parse(tag);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return null;
		} catch (Exception e) {
			LOGGER.info("Could not reach {}, skipping the update check: {}", api, e.toString());
			return null;
		}
	}
}
