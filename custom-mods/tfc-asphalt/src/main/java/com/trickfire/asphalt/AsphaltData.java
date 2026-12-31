package com.trickfire.asphalt;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import com.trickfire.asphalt.AsphaltBlocks.Family;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SingleItemRecipeBuilder;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * Everything under `src/generated/resources` comes from here: models, loot,
 * recipes, tags and names for forty-eight blocks nobody wants to write by hand.
 * Run `./gradlew runData` after changing any of it and commit what it writes.
 */
@EventBusSubscriber(modid = AsphaltMod.ID)
public final class AsphaltData {

	/** Plain asphalt, which the stonecutter takes as well. */
	private static final ResourceLocation DIESEL_GENERATORS_ASPHALT = ResourceLocation
			.fromNamespaceAndPath("createdieselgenerators", "asphalt_block");

	/** Shipped by tfc-spawnguard, added to from here so that mod stays unaware of this one. */
	private static final TagKey<Block> NO_MOB_SPAWN = TagKey.create(Registries.BLOCK,
			ResourceLocation.fromNamespaceAndPath("tfc_spawnguard", "no_mob_spawn"));

	private AsphaltData() {
	}

	@SubscribeEvent
	public static void gather(GatherDataEvent event) {
		DataGenerator generator = event.getGenerator();
		PackOutput output = generator.getPackOutput();
		CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();
		ExistingFileHelper files = event.getExistingFileHelper();

		generator.addProvider(event.includeClient(), new BlockStateGen(output, files));
		generator.addProvider(event.includeClient(), new ItemModelGen(output, files));
		generator.addProvider(event.includeClient(), new LanguageGen(output));

		BlockTagGen blockTags = generator.addProvider(event.includeServer(), new BlockTagGen(output, lookup, files));
		generator.addProvider(event.includeServer(),
				new ItemTagGen(output, lookup, blockTags.contentsGetter(), files));
		generator.addProvider(event.includeServer(), new RecipeGen(output, lookup));
		generator.addProvider(event.includeServer(), new LootGen(output, lookup));
	}

	private static Block[] everything() {
		return AsphaltBlocks.all().toArray(Block[]::new);
	}

	/** `light_blue` to `Light Blue`. */
	private static String title(String serialized) {
		return Arrays.stream(serialized.split("_"))
				.map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
				.collect(Collectors.joining(" "));
	}

	private static final class BlockStateGen extends BlockStateProvider {

		BlockStateGen(PackOutput output, ExistingFileHelper files) {
			super(output, AsphaltMod.ID, files);
		}

		@Override
		protected void registerStatesAndModels() {
			for (Family family : AsphaltBlocks.FAMILIES) {
				ResourceLocation texture = modLoc("block/" + family.base());
				ResourceLocation cube = modLoc("block/" + family.base() + "_block");

				simpleBlock(family.block().get(), models().cubeAll(family.base() + "_block", texture));
				slabBlock(family.slab().get(), cube, texture);
				stairsBlock(family.stairs().get(), texture);
			}
		}
	}

	private static final class ItemModelGen extends ItemModelProvider {

		ItemModelGen(PackOutput output, ExistingFileHelper files) {
			super(output, AsphaltMod.ID, files);
		}

		@Override
		protected void registerModels() {
			for (Family family : AsphaltBlocks.FAMILIES) {
				for (String name : List.of(family.base() + "_block", family.base() + "_slab",
						family.base() + "_stairs")) {
					withExistingParent(name, modLoc("block/" + name));
				}
			}
		}
	}

	private static final class LanguageGen extends LanguageProvider {

		LanguageGen(PackOutput output) {
			super(output, AsphaltMod.ID, "en_us");
		}

		@Override
		protected void addTranslations() {
			for (Family family : AsphaltBlocks.FAMILIES) {
				String colour = title(family.color().getSerializedName());
				addBlock(family.block(), colour + " Asphalt Block");
				addBlock(family.slab(), colour + " Asphalt Slab");
				addBlock(family.stairs(), colour + " Asphalt Stairs");
			}
		}
	}

	private static final class BlockTagGen extends BlockTagsProvider {

		BlockTagGen(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper files) {
			super(output, lookup, AsphaltMod.ID, files);
		}

		@Override
		protected void addTags(HolderLookup.Provider provider) {
			tag(BlockTags.MINEABLE_WITH_PICKAXE).add(everything());
			tag(NO_MOB_SPAWN).add(everything());
		}
	}

	private static final class ItemTagGen extends ItemTagsProvider {

		ItemTagGen(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
				CompletableFuture<TagsProvider.TagLookup<Block>> blockTags, ExistingFileHelper files) {
			super(output, lookup, blockTags, AsphaltMod.ID, files);
		}

		@Override
		protected void addTags(HolderLookup.Provider provider) {
			IntrinsicTagAppender<Item> coloured = tag(AsphaltBlocks.COLOURED_ASPHALT_BLOCKS);
			for (Family family : AsphaltBlocks.FAMILIES) {
				coloured.add(family.block().get().asItem());
			}

			tag(AsphaltBlocks.ASPHALT_BLOCKS)
					.addOptional(DIESEL_GENERATORS_ASPHALT)
					.addTag(AsphaltBlocks.COLOURED_ASPHALT_BLOCKS);
		}
	}

	private static final class RecipeGen extends RecipeProvider {

		RecipeGen(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
			super(output, lookup);
		}

		@Override
		protected void buildRecipes(RecipeOutput output) {
			Ingredient asphalt = Ingredient.of(AsphaltBlocks.ASPHALT_BLOCKS);

			for (Family family : AsphaltBlocks.FAMILIES) {
				cut(output, asphalt, family.block().get(), family.base() + "_block", 1);
				cut(output, asphalt, family.slab().get(), family.base() + "_slab", 2);
				cut(output, asphalt, family.stairs().get(), family.base() + "_stairs", 1);
			}
		}

		private void cut(RecipeOutput output, Ingredient from, ItemLike result, String name, int count) {
			SingleItemRecipeBuilder.stonecutting(from, RecipeCategory.BUILDING_BLOCKS, result, count)
					.unlockedBy("has_asphalt", has(AsphaltBlocks.ASPHALT_BLOCKS))
					.save(output, ResourceLocation.fromNamespaceAndPath(AsphaltMod.ID, "stonecutting/" + name));
		}
	}

	private static final class LootGen extends LootTableProvider {

		LootGen(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
			super(output, Set.of(),
					List.of(new LootTableProvider.SubProviderEntry(BlockLoot::new, LootContextParamSets.BLOCK)),
					lookup);
		}
	}

	private static final class BlockLoot extends BlockLootSubProvider {

		BlockLoot(HolderLookup.Provider registries) {
			super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
		}

		@Override
		protected void generate() {
			for (Family family : AsphaltBlocks.FAMILIES) {
				dropSelf(family.block().get());
				add(family.slab().get(), createSlabItemTable(family.slab().get()));
				dropSelf(family.stairs().get());
			}
		}

		@Override
		protected Iterable<Block> getKnownBlocks() {
			return AsphaltBlocks.all();
		}
	}
}
