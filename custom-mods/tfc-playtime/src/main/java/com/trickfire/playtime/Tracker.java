package com.trickfire.playtime;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Decides who is AFK and counts everyone else's time.
 *
 * <p>Activity means looking around, or doing something the server hears about
 * as an event. Walking on its own deliberately does not count: on a Create pack
 * a player parked on a moving contraption, train or boat changes position
 * forever without touching the keyboard, which is exactly the case this is
 * meant to catch. Nobody plays for fifteen minutes without moving the mouse.
 */
@EventBusSubscriber(modid = PlaytimeMod.ID)
final class Tracker {

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int TICKS_PER_SECOND = 20;

	private static final Map<UUID, Session> SESSIONS = new HashMap<>();

	@Nullable
	private static Ledger ledger;

	private static int ticksUntilExport;

	/** Per-connection state. Playtime itself lives in the ledger. */
	private static final class Session {
		float yRot;
		float xRot;
		int idleTicks;
		int partialSecondTicks;
		boolean afk;
		long afkSince;

		Session(ServerPlayer player) {
			this.yRot = player.getYRot();
			this.xRot = player.getXRot();
		}
	}

	private Tracker() {
	}

	@SubscribeEvent
	private static void onServerStarted(ServerStartedEvent event) {
		ledger = Ledger.open(event.getServer());
		ticksUntilExport = 0;
	}

	@SubscribeEvent
	private static void onServerStopping(ServerStoppingEvent event) {
		flush();
		SESSIONS.clear();
		ledger = null;
	}

	@SubscribeEvent
	private static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || ledger == null) {
			return;
		}

		SESSIONS.put(player.getUUID(), new Session(player));
		ledger.entry(player.getUUID(), player.getGameProfile().getName(), now());
	}

	@SubscribeEvent
	private static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) {
			return;
		}

		SESSIONS.remove(player.getUUID());

		if (ledger != null) {
			ledger.entry(player.getUUID(), player.getGameProfile().getName(), now()).lastSeen = now();
			flush();
		}
	}

	@SubscribeEvent
	private static void onTick(ServerTickEvent.Post event) {
		if (ledger == null) {
			return;
		}

		MinecraftServer server = event.getServer();
		int afkTicks = PlaytimeConfig.AFK_MINUTES.get() * 60 * TICKS_PER_SECOND;

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Session session = SESSIONS.get(player.getUUID());
			if (session == null) {
				// Joined before the mod had a ledger, or a reload dropped us.
				session = new Session(player);
				SESSIONS.put(player.getUUID(), session);
			}

			if (player.getYRot() != session.yRot || player.getXRot() != session.xRot) {
				session.yRot = player.getYRot();
				session.xRot = player.getXRot();
				wake(player, session);
			} else {
				session.idleTicks++;
			}

			if (!session.afk && session.idleTicks >= afkTicks) {
				session.afk = true;
				session.afkSince = now();
				session.partialSecondTicks = 0;
				player.refreshTabListName();
				LOGGER.debug("{} is AFK", player.getGameProfile().getName());
			}

			if (!session.afk && ++session.partialSecondTicks >= TICKS_PER_SECOND) {
				session.partialSecondTicks = 0;
				Ledger.Entry entry = ledger.entry(player.getUUID(), player.getGameProfile().getName(), now());
				entry.activeSeconds++;
				entry.lastSeen = now();
			}
		}

		if (--ticksUntilExport <= 0) {
			ticksUntilExport = PlaytimeConfig.EXPORT_INTERVAL_SECONDS.get() * TICKS_PER_SECOND;
			flush();
		}
	}

	/**
	 * The only place the player list name is touched. Leaving the display name
	 * null for everyone who is not AFK keeps the vanilla name component intact,
	 * which is what Show Your Identity draws its pronouns and flags next to.
	 */
	@SubscribeEvent
	private static void onTabListName(PlayerEvent.TabListNameFormat event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || !PlaytimeConfig.TAB_TAG.get()) {
			return;
		}

		Session session = SESSIONS.get(player.getUUID());
		if (session == null || !session.afk) {
			return;
		}

		event.setDisplayName(Component.empty()
				.append(player.getName().copy().withStyle(ChatFormatting.GRAY))
				.append(Component.literal(PlaytimeConfig.TAB_TAG_TEXT.get()).withStyle(ChatFormatting.DARK_GRAY)));
	}

	/** Puts a player back to active, whether they moved or asked to come back. */
	static void wake(ServerPlayer player) {
		Session session = SESSIONS.get(player.getUUID());
		if (session != null) {
			wake(player, session);
		}
	}

	/** Marks a player AFK on request, without waiting out the timer. */
	static void sleep(ServerPlayer player) {
		Session session = SESSIONS.get(player.getUUID());
		if (session == null || session.afk) {
			return;
		}

		session.afk = true;
		session.afkSince = now();
		session.idleTicks = PlaytimeConfig.AFK_MINUTES.get() * 60 * TICKS_PER_SECOND;
		session.partialSecondTicks = 0;
		player.refreshTabListName();
	}

	@Nullable
	static Ledger ledger() {
		return ledger;
	}

	private static void wake(ServerPlayer player, Session session) {
		session.idleTicks = 0;

		if (session.afk) {
			session.afk = false;
			session.afkSince = 0L;
			player.refreshTabListName();
			LOGGER.debug("{} is back", player.getGameProfile().getName());
		}
	}

	private static void flush() {
		if (ledger == null) {
			return;
		}

		Map<UUID, Ledger.Snapshot> live = new HashMap<>();
		SESSIONS.forEach((uuid, session) -> live.put(uuid, new Ledger.Snapshot(session.afk, session.afkSince)));
		ledger.write(live);
	}

	private static long now() {
		return System.currentTimeMillis() / 1000L;
	}

	// Everything below is only here so that someone mining or crafting while
	// staring dead ahead does not get called AFK.

	@SubscribeEvent
	private static void onBreak(BlockEvent.BreakEvent event) {
		if (event.getPlayer() instanceof ServerPlayer player) {
			wake(player);
		}
	}

	@SubscribeEvent
	private static void onPlace(BlockEvent.EntityPlaceEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			wake(player);
		}
	}

	@SubscribeEvent
	private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			wake(player);
		}
	}

	@SubscribeEvent
	private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			wake(player);
		}
	}

	@SubscribeEvent
	private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			wake(player);
		}
	}

	@SubscribeEvent
	private static void onAttack(AttackEntityEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			wake(player);
		}
	}

	@SubscribeEvent
	private static void onContainerOpen(PlayerContainerEvent.Open event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			wake(player);
		}
	}

	@SubscribeEvent
	private static void onChat(ServerChatEvent event) {
		wake(event.getPlayer());
	}

	@SubscribeEvent
	private static void onCommand(CommandEvent event) {
		if (event.getParseResults().getContext().getSource().getEntity() instanceof ServerPlayer player) {
			wake(player);
		}
	}
}
