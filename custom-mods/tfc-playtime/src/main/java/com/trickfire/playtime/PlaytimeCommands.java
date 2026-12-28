package com.trickfire.playtime;

import java.util.List;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /playtime [player|top]} and {@code /afk}. */
@EventBusSubscriber(modid = PlaytimeMod.ID)
final class PlaytimeCommands {

	private static final int TOP_LIMIT = 10;

	private static final SuggestionProvider<CommandSourceStack> KNOWN_NAMES = (context, builder) -> {
		Ledger ledger = Tracker.ledger();
		return SharedSuggestionProvider.suggest(ledger == null ? List.of() : ledger.names(), builder);
	};

	private PlaytimeCommands() {
	}

	@SubscribeEvent
	private static void register(RegisterCommandsEvent event) {
		LiteralArgumentBuilder<CommandSourceStack> playtime = Commands.literal("playtime")
				.executes(PlaytimeCommands::self)
				.then(Commands.literal("top").executes(PlaytimeCommands::top))
				.then(Commands.argument("player", StringArgumentType.word())
						.suggests(KNOWN_NAMES)
						.executes(PlaytimeCommands::other));

		event.getDispatcher().register(playtime);

		event.getDispatcher().register(Commands.literal("afk")
				.requires(source -> source.getEntity() instanceof ServerPlayer)
				.executes(PlaytimeCommands::afk));
	}

	private static int self(CommandContext<CommandSourceStack> context) {
		ServerPlayer player = context.getSource().getPlayer();
		if (player == null) {
			context.getSource().sendFailure(Component.literal("Only a player can ask about their own playtime."));
			return 0;
		}
		return report(context, player.getGameProfile().getName(), "You have");
	}

	private static int other(CommandContext<CommandSourceStack> context) {
		return report(context, StringArgumentType.getString(context, "player"), null);
	}

	private static int report(CommandContext<CommandSourceStack> context, String name, String subject) {
		Ledger ledger = Tracker.ledger();
		Ledger.Entry entry = ledger == null ? null : ledger.byName(name);

		if (entry == null) {
			context.getSource().sendFailure(Component.literal("No playtime on record for " + name + "."));
			return 0;
		}

		Component line = Component.literal(subject == null ? entry.name + " has " : subject)
				.append(Component.literal(format(entry.activeSeconds)).withStyle(ChatFormatting.GOLD))
				.append(Component.literal(" of active playtime."));

		context.getSource().sendSuccess(() -> line, false);
		return 1;
	}

	private static int top(CommandContext<CommandSourceStack> context) {
		Ledger ledger = Tracker.ledger();
		List<Ledger.Entry> rows = ledger == null ? List.of() : ledger.top(TOP_LIMIT);

		if (rows.isEmpty()) {
			context.getSource().sendFailure(Component.literal("Nobody has any playtime on record yet."));
			return 0;
		}

		Component message = Component.literal("Most active players").withStyle(ChatFormatting.BOLD);
		for (int i = 0; i < rows.size(); i++) {
			Ledger.Entry entry = rows.get(i);
			message = message.copy()
					.append(Component.literal("\n" + (i + 1) + ". ").withStyle(ChatFormatting.DARK_GRAY))
					.append(Component.literal(entry.name))
					.append(Component.literal(" - " + format(entry.activeSeconds)).withStyle(ChatFormatting.GOLD));
		}

		Component out = message;
		context.getSource().sendSuccess(() -> out, false);
		return rows.size();
	}

	/**
	 * Marks the caller AFK straight away instead of making them wait out the
	 * timer. There is no command to come back on purpose: any activity at all
	 * clears it, and running a command counts as activity, so a toggle here
	 * would undo itself.
	 */
	private static int afk(CommandContext<CommandSourceStack> context) {
		ServerPlayer player = context.getSource().getPlayer();
		if (player == null) {
			return 0;
		}

		Tracker.sleep(player);
		context.getSource().sendSuccess(
				() -> Component.literal("Marked you AFK. Your playtime stops until you move again.")
						.withStyle(ChatFormatting.GRAY),
				false);

		return 1;
	}

	static String format(long seconds) {
		long hours = seconds / 3600L;
		long minutes = seconds % 3600L / 60L;

		if (hours == 0) {
			return minutes + "m";
		}
		return hours + "h " + minutes + "m";
	}
}
