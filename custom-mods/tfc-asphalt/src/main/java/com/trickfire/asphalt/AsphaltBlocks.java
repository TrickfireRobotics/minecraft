package com.trickfire.asphalt;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Asphalt in the sixteen dye colours, three shapes each, with the properties
 * Diesel Generators gives its own.
 *
 * <p>The properties are copied by value rather than from the block itself,
 * which keeps this mod off the Diesel Generators classpath and out of its load
 * order. The pair to watch is the speed factor and the andesite base: both come
 * from `CDGBlocks`, and neither is something a colour should change.
 */
public final class AsphaltBlocks {

	/** Asphalt is 25% faster to walk on than the ground next to it. */
	private static final float SPEED_FACTOR = 1.25F;

	private static final ResourceLocation DIESEL_GENERATORS_TAB = ResourceLocation
			.fromNamespaceAndPath("createdieselgenerators", "cdg_creative_tab");

	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AsphaltMod.ID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AsphaltMod.ID);

	/** What a stonecutter will take to cut any of this. Holds plain asphalt too. */
	public static final TagKey<Item> ASPHALT_BLOCKS = TagKey.create(Registries.ITEM,
			ResourceLocation.fromNamespaceAndPath(AsphaltMod.ID, "asphalt_blocks"));

	/** The same without plain asphalt, so cutting back to plain is not offered to plain. */
	public static final TagKey<Item> COLOURED_ASPHALT_BLOCKS = TagKey.create(Registries.ITEM,
			ResourceLocation.fromNamespaceAndPath(AsphaltMod.ID, "coloured_asphalt_blocks"));

	public static final List<Family> FAMILIES = register();

	public record Family(DyeColor color, DeferredBlock<Block> block, DeferredBlock<SlabBlock> slab,
			DeferredBlock<StairBlock> stairs) {

		/** `red_asphalt`, which every id and texture here is built from. */
		public String base() {
			return color.getSerializedName() + "_asphalt";
		}
	}

	private AsphaltBlocks() {
	}

	public static void register(IEventBus modBus) {
		BLOCKS.register(modBus);
		ITEMS.register(modBus);
		modBus.addListener(AsphaltBlocks::fillCreativeTab);
	}

	/** Every block this mod adds, in creative tab order. */
	public static List<Block> all() {
		List<Block> blocks = new ArrayList<>();
		FAMILIES.forEach(f -> blocks.add(f.block().get()));
		FAMILIES.forEach(f -> blocks.add(f.slab().get()));
		FAMILIES.forEach(f -> blocks.add(f.stairs().get()));
		return blocks;
	}

	private static List<Family> register() {
		List<Family> families = new ArrayList<>();

		for (DyeColor color : DyeColor.values()) {
			String base = color.getSerializedName() + "_asphalt";

			DeferredBlock<Block> block = BLOCKS.registerBlock(base + "_block", Block::new, properties(color));
			DeferredBlock<SlabBlock> slab = BLOCKS.registerBlock(base + "_slab", SlabBlock::new, properties(color));
			DeferredBlock<StairBlock> stairs = BLOCKS.registerBlock(base + "_stairs",
					p -> new StairBlock(Blocks.ANDESITE_STAIRS.defaultBlockState(), p), properties(color));

			ITEMS.registerSimpleBlockItem(block);
			ITEMS.registerSimpleBlockItem(slab);
			ITEMS.registerSimpleBlockItem(stairs);

			families.add(new Family(color, block, slab, stairs));
		}

		return List.copyOf(families);
	}

	private static BlockBehaviour.Properties properties(DyeColor color) {
		return BlockBehaviour.Properties.ofFullCopy(Blocks.ANDESITE)
				.mapColor(color.getMapColor())
				.speedFactor(SPEED_FACTOR);
	}

	/**
	 * Sixteen colours belong next to the asphalt they are cut from, so they go
	 * into the Diesel Generators tab rather than one of their own. If that mod
	 * is gone the tab never exists and this never fires.
	 */
	private static void fillCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (!event.getTabKey().location().equals(DIESEL_GENERATORS_TAB)) {
			return;
		}
		all().forEach(event::accept);
	}
}
