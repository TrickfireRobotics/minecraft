package com.trickfire.foliage;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.sk89q.worldedit.world.generation.ConfiguredFeatureType;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /foliage}, which plants worldgen features across a WorldEdit
 * selection instead of a brush stroke.
 */
@EventBusSubscriber(modid = FoliageMod.ID)
final class FoliageCommand {

	private static final int LIST_LIMIT = 40;

	/** Blocks of clear ground a trunk claims around itself. */
	static final int DEFAULT_SPACING = 6;

	/**
	 * How far the noise pattern is squeezed. The biome's own value is 1, which
	 * puts a grove or a clearing well over a hundred blocks across, so most
	 * selections sit inside one lobe and come out evenly thick.
	 */
	static final double DEFAULT_PATCH = 3.0;

	private FoliageCommand() {
	}

	@SubscribeEvent
	private static void register(RegisterCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("foliage")
				.requires(source -> source.hasPermission(2))
				.then(Commands.literal("preset")
						.then(Commands.argument("preset", StringArgumentType.word())
								.suggests(FoliageCommand::suggestPresets)
								.executes(context -> runPreset(context, 1.0, DEFAULT_SPACING, DEFAULT_PATCH))
								.then(Commands.argument("scale", DoubleArgumentType.doubleArg(0.0, 20.0))
										.executes(context -> runPreset(context,
												DoubleArgumentType.getDouble(context, "scale"), DEFAULT_SPACING,
												DEFAULT_PATCH))
										.then(Commands.argument("spacing", IntegerArgumentType.integer(0, 16))
												.executes(context -> runPreset(context,
														DoubleArgumentType.getDouble(context, "scale"),
														IntegerArgumentType.getInteger(context, "spacing"),
														DEFAULT_PATCH))
												.then(Commands.argument("patch", DoubleArgumentType.doubleArg(0.25, 16.0))
														.executes(context -> runPreset(context,
																DoubleArgumentType.getDouble(context, "scale"),
																IntegerArgumentType.getInteger(context, "spacing"),
																DoubleArgumentType.getDouble(context, "patch"))))))))
				.then(Commands.literal("feature")
						.then(Commands.argument("feature", ResourceLocationArgument.id())
								.suggests(FoliageCommand::suggestFeatures)
								.then(Commands.argument("density", DoubleArgumentType.doubleArg(0.0, 100.0))
										.executes(FoliageCommand::runFeature))))
				.then(Commands.literal("list")
						.executes(context -> list(context, ""))
						.then(Commands.argument("filter", StringArgumentType.word())
								.executes(context -> list(context,
										StringArgumentType.getString(context, "filter"))))));
	}

	private static int runPreset(CommandContext<CommandSourceStack> context, double scale, int spacing,
			double patch) throws CommandSyntaxException {
		String id = StringArgumentType.getString(context, "preset");
		Preset preset = Presets.get(id);

		if (preset == null) {
			context.getSource().sendFailure(Component.literal(
					"No preset called \"" + id + "\". Try /foliage list."));
			return 0;
		}

		return paint(context, preset.layers(), scale, spacing, patch, preset.name());
	}

	private static int runFeature(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		String feature = ResourceLocationArgument.getId(context, "feature").toString();
		double density = DoubleArgumentType.getDouble(context, "density");

		// a hand-typed density is a plain percentage of columns, so turn it into
		// the per-chunk share the layers use
		Preset.Layer layer = new Preset.Layer(feature, density / 100.0 * 256.0, null, false);
		return paint(context, List.of(layer), 1.0, 0, DEFAULT_PATCH, feature);
	}

	private static int paint(CommandContext<CommandSourceStack> context, List<Preset.Layer> layers,
			double scale, int spacing, double patch, String what) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		ServerPlayer player = source.getPlayerOrException();

		FoliagePainter.Result result;
		try {
			result = FoliagePainter.paint(player, layers, scale, spacing, patch);
		} catch (FoliageException e) {
			source.sendFailure(Component.literal(e.getMessage()));
			return 0;
		}

		if (!result.missing().isEmpty()) {
			source.sendSuccess(() -> Component
					.literal("Skipped " + result.missing().size() + " feature(s) that are not loaded: "
							+ String.join(", ", result.missing()))
					.withStyle(ChatFormatting.YELLOW), false);
		}

		source.sendSuccess(() -> Component.literal(
				"Planted " + result.placed() + " from " + what + " across " + result.layers()
						+ " layer(s). //undo reverts all of it."),
				true);

		return result.placed();
	}

	private static int list(CommandContext<CommandSourceStack> context, String filter) {
		String needle = filter.toLowerCase(Locale.ROOT);
		List<String> matches = Presets.all().keySet().stream()
				.filter(id -> needle.isEmpty() || id.contains(needle))
				.toList();

		if (matches.isEmpty()) {
			context.getSource().sendFailure(Component.literal("No presets match \"" + filter + "\"."));
			return 0;
		}

		String shown = String.join(", ", matches.subList(0, Math.min(matches.size(), LIST_LIMIT)));
		String tail = matches.size() > LIST_LIMIT
				? " ... and " + (matches.size() - LIST_LIMIT) + " more, narrow it with /foliage list <text>"
				: "";

		context.getSource().sendSuccess(
				() -> Component.literal(matches.size() + " preset(s): " + shown + tail), false);
		return matches.size();
	}

	private static CompletableFuture<Suggestions> suggestPresets(CommandContext<CommandSourceStack> context,
			SuggestionsBuilder builder) {
		return SharedSuggestionProvider.suggest(Presets.all().keySet(), builder);
	}

	private static CompletableFuture<Suggestions> suggestFeatures(CommandContext<CommandSourceStack> context,
			SuggestionsBuilder builder) {
		return SharedSuggestionProvider.suggest(ConfiguredFeatureType.REGISTRY.keySet(), builder);
	}
}
