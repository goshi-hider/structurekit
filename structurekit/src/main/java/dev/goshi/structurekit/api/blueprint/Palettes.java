package dev.goshi.structurekit.api.blueprint;

import net.minecraft.resources.Identifier;

public final class Palettes {
	public static final Palette VILLAGE_PLAINS;
	public static final Palette VILLAGE_DESERT;
	public static final Palette VILLAGE_SAVANNA;
	public static final Palette VILLAGE_SNOWY;
	public static final Palette VILLAGE_TAIGA;
	public static final Palette NETHER;
	public static final Palette STONE;
	public static final Palette RUIN;

	static {
		VILLAGE_PLAINS = wood("village_plains", "oak", "minecraft:cobblestone", "minecraft:cobblestone_wall");
		VILLAGE_SAVANNA = wood("village_savanna", "acacia", "minecraft:cobblestone", "minecraft:cobblestone_wall");
		VILLAGE_SNOWY = wood("village_snowy", "spruce", "minecraft:cobblestone", "minecraft:cobblestone_wall");
		VILLAGE_TAIGA = wood("village_taiga", "spruce", "minecraft:mossy_cobblestone", "minecraft:mossy_cobblestone_wall");
		VILLAGE_DESERT = Palette.builder(id("village_desert"))
				.put(Role.WALL, "minecraft:sandstone").put(Role.FLOOR, "minecraft:smooth_sandstone")
				.put(Role.ROOF, "minecraft:cut_sandstone").put(Role.ACCENT, "minecraft:chiseled_sandstone")
				.put(Role.PILLAR, "minecraft:cut_sandstone").put(Role.STAIR, "minecraft:sandstone_stairs")
				.put(Role.SLAB, "minecraft:sandstone_slab").put(Role.GLASS, "minecraft:glass")
				.put(Role.GLASS_PANE, "minecraft:glass_pane").put(Role.DOOR, "minecraft:jungle_door")
				.put(Role.TRAPDOOR, "minecraft:jungle_trapdoor").put(Role.FENCE, "minecraft:jungle_fence")
				.put(Role.FENCE_GATE, "minecraft:jungle_fence_gate").put(Role.LOW_WALL, "minecraft:sandstone_wall")
				.put(Role.LIGHT, "minecraft:lantern").put(Role.FOUNDATION, "minecraft:sandstone")
				.put(Role.SIGN, "minecraft:jungle_sign").put(Role.WALL_SIGN, "minecraft:jungle_wall_sign")
				.register();
		NETHER = Palette.builder(id("nether"))
				.put(Role.WALL, "minecraft:polished_blackstone_bricks").put(Role.FLOOR, "minecraft:blackstone")
				.put(Role.ROOF, "minecraft:nether_bricks").put(Role.ACCENT, "minecraft:gilded_blackstone")
				.put(Role.PILLAR, "minecraft:polished_blackstone").put(Role.STAIR, "minecraft:polished_blackstone_brick_stairs")
				.put(Role.ROOF_STAIR, "minecraft:nether_brick_stairs").put(Role.SLAB, "minecraft:polished_blackstone_brick_slab")
				.put(Role.ROOF_SLAB, "minecraft:nether_brick_slab").put(Role.GLASS, "minecraft:tinted_glass")
				.put(Role.GLASS_PANE, "minecraft:iron_bars").put(Role.DOOR, "minecraft:crimson_door")
				.put(Role.TRAPDOOR, "minecraft:crimson_trapdoor").put(Role.FENCE, "minecraft:nether_brick_fence")
				.put(Role.FENCE_GATE, "minecraft:crimson_fence_gate").put(Role.LOW_WALL, "minecraft:blackstone_wall")
				.put(Role.LIGHT, "minecraft:soul_lantern").put(Role.FOUNDATION, "minecraft:blackstone")
				.put(Role.SIGN, "minecraft:crimson_sign").put(Role.WALL_SIGN, "minecraft:crimson_wall_sign")
				.register();
		STONE = Palette.builder(id("stone"))
				.put(Role.WALL, "minecraft:stone_bricks").put(Role.FLOOR, "minecraft:smooth_stone")
				.put(Role.ROOF, "minecraft:stone_bricks").put(Role.ACCENT, "minecraft:chiseled_stone_bricks")
				.put(Role.PILLAR, "minecraft:polished_andesite").put(Role.STAIR, "minecraft:stone_brick_stairs")
				.put(Role.SLAB, "minecraft:stone_brick_slab").put(Role.GLASS, "minecraft:glass")
				.put(Role.GLASS_PANE, "minecraft:glass_pane").put(Role.DOOR, "minecraft:iron_door")
				.put(Role.TRAPDOOR, "minecraft:iron_trapdoor").put(Role.FENCE, "minecraft:oak_fence")
				.put(Role.FENCE_GATE, "minecraft:oak_fence_gate").put(Role.LOW_WALL, "minecraft:stone_brick_wall")
				.put(Role.LIGHT, "minecraft:lantern").put(Role.FOUNDATION, "minecraft:stone_bricks")
				.put(Role.SIGN, "minecraft:oak_sign").put(Role.WALL_SIGN, "minecraft:oak_wall_sign")
				.register();
		RUIN = Palette.builder(id("ruin")).parent(STONE)
				.variant(Role.WALL, "minecraft:stone_bricks", 5).variant(Role.WALL, "minecraft:mossy_stone_bricks", 3)
				.variant(Role.WALL, "minecraft:cracked_stone_bricks", 3)
				.variant(Role.FLOOR, "minecraft:cobblestone", 3).variant(Role.FLOOR, "minecraft:mossy_cobblestone", 2)
				.variant(Role.STAIR, "minecraft:stone_brick_stairs", 3).variant(Role.STAIR, "minecraft:mossy_stone_brick_stairs", 2)
				.variant(Role.SLAB, "minecraft:stone_brick_slab", 3).variant(Role.SLAB, "minecraft:mossy_stone_brick_slab", 2)
				.variant(Role.LOW_WALL, "minecraft:stone_brick_wall", 3).variant(Role.LOW_WALL, "minecraft:mossy_stone_brick_wall", 2)
				.register();
	}

	private Palettes() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("structurekit", path);
	}

	private static Palette wood(String name, String wood, String foundation, String lowWall) {
		return Palette.builder(id(name))
				.put(Role.WALL, "minecraft:" + wood + "_planks").put(Role.FLOOR, "minecraft:" + wood + "_planks")
				.put(Role.ROOF, "minecraft:" + wood + "_planks").put(Role.ACCENT, "minecraft:stripped_" + wood + "_log")
				.put(Role.PILLAR, "minecraft:" + wood + "_log").put(Role.STAIR, "minecraft:" + wood + "_stairs")
				.put(Role.SLAB, "minecraft:" + wood + "_slab").put(Role.GLASS, "minecraft:glass")
				.put(Role.GLASS_PANE, "minecraft:glass_pane").put(Role.DOOR, "minecraft:" + wood + "_door")
				.put(Role.TRAPDOOR, "minecraft:" + wood + "_trapdoor").put(Role.FENCE, "minecraft:" + wood + "_fence")
				.put(Role.FENCE_GATE, "minecraft:" + wood + "_fence_gate").put(Role.LOW_WALL, lowWall)
				.put(Role.LIGHT, "minecraft:lantern").put(Role.FOUNDATION, foundation)
				.put(Role.ROOF_STAIR, "minecraft:" + (wood.equals("oak") ? "cobblestone" : wood) + "_stairs")
				.put(Role.SIGN, "minecraft:" + wood + "_sign").put(Role.WALL_SIGN, "minecraft:" + wood + "_wall_sign")
				.register();
	}

	static void ensureLoaded() {
	}
}
