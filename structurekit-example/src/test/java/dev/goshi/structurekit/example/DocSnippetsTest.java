package dev.goshi.structurekit.example;

import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.attach.Anchor;
import dev.goshi.structurekit.api.attach.VanillaPieces;
import dev.goshi.structurekit.api.attach.VanillaStructures;
import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.BlueprintPlacer;
import dev.goshi.structurekit.api.blueprint.EntitySpec;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Feature;
import dev.goshi.structurekit.api.blueprint.Features;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.blueprint.RoofStyle;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.condition.Condition;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.api.condition.Difficulty;
import dev.goshi.structurekit.api.event.PieceSource;
import dev.goshi.structurekit.api.event.StructureKitEvents;
import dev.goshi.structurekit.api.inject.VillagePools;
import dev.goshi.structurekit.api.inject.VillageType;
import dev.goshi.structurekit.api.nbt.NbtBlueprints;
import dev.goshi.structurekit.api.nbt.NbtOptions;
import dev.goshi.structurekit.api.preset.BastionLike;
import dev.goshi.structurekit.api.preset.DungeonSmall;
import dev.goshi.structurekit.api.preset.StrongholdLike;
import dev.goshi.structurekit.api.processor.BlockProcessor;
import dev.goshi.structurekit.api.processor.Processors;
import dev.goshi.structurekit.api.room.Theme;
import dev.goshi.structurekit.api.structure.Arrangement;
import dev.goshi.structurekit.api.structure.GenStep;
import dev.goshi.structurekit.api.structure.HeightRule;
import dev.goshi.structurekit.api.structure.LootHook;
import dev.goshi.structurekit.api.structure.Placement;
import dev.goshi.structurekit.api.structure.SpawnArea;
import dev.goshi.structurekit.api.structure.SpawnGroup;
import dev.goshi.structurekit.api.structure.TerrainAdaptation;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static dev.goshi.structurekit.api.room.RoomRules.*;
import static org.junit.jupiter.api.Assertions.*;

class DocSnippetsTest {
	static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mymod", path); }

	static final Blueprint HOUSE = Blueprint.builder(id("house"), 9, 10, 9)
			.palette(Palettes.VILLAGE_PLAINS)
			.tags("houses", "village")
			.foundation(Role.FOUNDATION, 6).clearAbove(1)
			.floor(0, 0, 0, 8, 8, Role.FLOOR)
			.clear(1, 1, 1, 7, 3, 7)
			.walls(0, 1, 0, 8, 4, 8, Role.WALL)
			.roof(RoofStyle.GABLED, 0, 5, 0, 8, 8, Role.WALL)
			.door(4, 1, 0, Facing.NORTH)
			.window(2, 2, 8, 3, 3, 8)
			.chest(1, 1, 6, Facing.EAST, LootTables.VILLAGE_HOUSE)
			.bed(6, 1, 5, Facing.SOUTH, "red")
			.lantern(4, 3, 4, true)
			.connector("entrance", ConnectorType.DOOR, 4, 1, 0, Facing.NORTH, 1, 2)
			.build();

	static final Blueprint SHRINE = Blueprint.builder(id("shrine"), 5, 2, 3)
			.layer(0, Map.of('#', Role.WALL, 'D', Role.DOOR), "#####", "#...#", "#####")
			.each(List.of(1, 3), (ctx, x) -> ctx.set(x, 1, 1, Role.LIGHT))
			.custom(ctx -> {
				if (ctx.hash(2, 1, 1, 7) % 2 == 0) ctx.set(2, 1, 1, BlockDef.of("minecraft:flower_pot"));
			})
			.build();

	static final Palette MOSSY = Palette.builder(id("mossy"))
			.parent(Palettes.STONE)
			.put(Role.WALL, "minecraft:mossy_stone_bricks")
			.variant(Role.WALL, "minecraft:cracked_stone_bricks", 1)
			.build();
	static final Role GLOW = Role.custom("glow", Role.LIGHT);

	static final Feature BRAZIER = (c, x, y, z, f) -> c.set(x, y, z, BlockDef.of("minecraft:soul_campfire", "lit", "true"));

	static final BlockProcessor NO_TORCHES = (ctx, block) -> block.id().equals("minecraft:torch") ? BlockDef.AIR : block;
	static final List<BlockProcessor> PROCESSORS = List.of(
			Processors.mossify(0.2),
			Processors.crack(0.1),
			Processors.decay(0.05),
			Processors.swap("minecraft:torch", "minecraft:soul_torch", 1.0),
			Processors.weighted("minecraft:blackstone", Map.of("minecraft:blackstone", 12, "minecraft:gilded_blackstone", 1)),
			Processors.lootFiller(LootTables.SIMPLE_DUNGEON, 0.5));

	@Test
	void snippetObjectsBuild() {
		BakedBlueprint b = HOUSE.bake(1, MOSSY, Rot.CW_90, Mirror.NONE);
		assertTrue(b.writtenCells() > 100);
		assertNotNull(SHRINE.bake(2, Palettes.STONE, Rot.NONE, Mirror.NONE));
		assertTrue(MOSSY.defines(Role.WALL));
		assertNotNull(GLOW);
		assertEquals(6, PROCESSORS.size());
		assertNotNull(NO_TORCHES);
		assertNotNull(ConnectorType.of("mymod:vent"));
		Condition cold = Conditions.anyOf(Conditions.biomeTag(Identifier.withDefaultNamespace("is_taiga")), Conditions.villageVariant(VillageType.SNOWY));
		assertNotNull(cold);
		assertNotNull(Arrangement.builder().add(HOUSE, 0, 0, 0).add(HOUSE, 12, 0, 0, Rot.CW_180).build());
		Theme crypt = DungeonSmall.theme(id("crypt"), MOSSY);
		assertTrue(StructureKit.generateLayout(crypt, 42).rooms().size() > 1);
		assertEquals("data/mymod/structurekit/houses/cabin.nbt", NbtBlueprints.resourcePath(id("houses/cabin")));
		assertNotNull(NbtOptions.DEFAULT.ignoreAir().role("minecraft:oak_planks", Role.WALL).palette(0));
		Box spot = new Box(0, 64, 0, 8, 70, 8);
		assertEquals(0, spot.minX());
	}

	static final class TinyWorld implements BlockWorld {
		final Map<String, BlockDef> blocks = new HashMap<>();
		@Override public int minY() { return -64; }
		@Override public int maxYExclusive() { return 320; }
		@Override public boolean isAir(int x, int y, int z) { return !blocks.containsKey(x + "," + y + "," + z) || blocks.get(x + "," + y + "," + z).isAir(); }
		@Override public boolean isLiquid(int x, int y, int z) { return false; }
		@Override public boolean isSolidGround(int x, int y, int z) { return y < 0; }
		@Override public void setBlock(int x, int y, int z, BlockDef def, boolean waterlog) { blocks.put(x + "," + y + "," + z, def); }
		@Override public void setBlockEntity(int x, int y, int z, BlockEntityData data, long lootSeed) { }
		@Override public void addEntity(EntitySpec spec, double x, double y, double z, float yaw) { }
	}

	@Test
	void houseIsTheSameWhetherPlacedAtOnceOrChunkByChunk() {
		BakedBlueprint baked = HOUSE.bake(123, Palettes.VILLAGE_DESERT, Rot.CW_90, Mirror.NONE);
		TinyWorld once = new TinyWorld();
		BlueprintPlacer.place(once, baked, 5, 0, 5, new Box(-100, -64, -100, 100, 319, 100));
		TinyWorld chunked = new TinyWorld();
		for (int cx = 0; cx <= 16; cx += 16)
			for (int cz = 0; cz <= 16; cz += 16)
				BlueprintPlacer.place(chunked, baked, 5, 0, 5, new Box(cx, -64, cz, cx + 15, 319, cz + 15));
		assertEquals(once.blocks, chunked.blocks);
		assertFalse(once.blocks.isEmpty());

		BakedBlueprint b = HOUSE.bake(1, Palettes.VILLAGE_DESERT, Rot.CW_90, Mirror.NONE);
		assertEquals("minecraft:sandstone", b.blockAt(0, 1, 0).id());
		int[] door = Blueprint.transformCell(9, 9, 4, 1, 0, Rot.CW_90, Mirror.NONE);
		assertTrue(b.blockAt(door[0], door[1], door[2]).id().endsWith("_door"));
	}

	@SuppressWarnings("unused")
	static void registering() {
		StructureKit.registerBlueprint(HOUSE);
		StructureKit.blueprint(id("house"));
		StructureKit.blueprintsWithTag("houses");
		Palette.builder(id("mossy2")).parent(Palettes.STONE).put(Role.WALL, "minecraft:mossy_stone_bricks").register();

		Blueprint cabin = NbtBlueprints.builder(id("houses/cabin"))
				.tags("houses")
				.connector("door", ConnectorType.DOOR, 3, 1, 0, Facing.NORTH, 1, 2)
				.build();
		Blueprint well = NbtBlueprints.builder(id("well"), NbtOptions.DEFAULT.ignoreAir().role("minecraft:oak_planks", Role.WALL)).build();
		List<Blueprint> all = NbtBlueprints.registerAll("mymod");
		Blueprint quick = NbtBlueprints.load(id("tent"));

		StructureKit.inject(id("houses"))
				.into(VillagePools.houses(VillageType.ALL))
				.priority(0)
				.when(Conditions.villageVariant(VillageType.SNOWY))
				.add(HOUSE, 4, o -> o.villagerAt(3, 0, 3))
				.register();
		StructureKit.inject(id("fewer_small_houses"))
				.into(VillagePools.houses(VillageType.PLAINS))
				.setTemplateWeight(Identifier.withDefaultNamespace("village/plains/houses/plains_small_house_1"), 1)
				.register();

		Condition notPeaceful = Conditions.register(id("not_peaceful"), Conditions.difficultyAtLeast(Difficulty.EASY));

		StructureKit.structure(id("ruined_tower"))
				.blueprint(HOUSE)
				.biomeTags(Identifier.withDefaultNamespace("is_forest"))
				.placement(Placement.randomSpread(24, 8))
				.height(HeightRule.surface())
				.terrain(TerrainAdaptation.BEARD_THIN).avoidWater()
				.step(GenStep.SURFACE_STRUCTURES)
				.when(notPeaceful)
				.spawns(SpawnGroup.MONSTER, SpawnArea.STRUCTURE, s -> s.add("minecraft:skeleton", 10, 1, 2))
				.loot(LootHook.replace(LootTables.SIMPLE_DUNGEON, LootTables.of("minecraft:chests/ruined_portal")))
				.processors(Processors.mossify(0.2))
				.afterPiece(ctx -> { })
				.afterStructure(ctx -> { })
				.register();

		Theme dungeon = Theme.builder(id("dungeon"))
				.start(HOUSE)
				.room(SHRINE, weight(6), tags("corridor"))
				.room(HOUSE, weight(1), tags("treasure"), max(2))
				.required(tag("treasure"), atLeast(1))
				.rooms(12, 30).maxDepth(12).maxBranching(3).verticalRange(-8, 8).allowLoops()
				.capDeadEnds(SHRINE)
				.build();
		StructureKit.registerTheme(dungeon);
		StructureKit.structure(id("dungeon")).theme(dungeon).step(GenStep.UNDERGROUND_STRUCTURES).height(HeightRule.fixedY(-30, 4)).register();

		StrongholdLike.structure(id("keep")).register();
		DungeonSmall.structure(id("crypt")).placement(Placement.randomSpread(28, 8)).register();
		Theme mine = BastionLike.theme(id("my_bastion"), MOSSY);

		Processors.register(id("no_torches"), NO_TORCHES);
		Processors.ref(id("no_torches"));
		Features.register(id("brazier"), BRAZIER);
		Blueprint.builder(id("camp"), 9, 3, 9).feature(BRAZIER, 4, 1, 4, Facing.NORTH).feature(id("brazier"), 2, 1, 2, Facing.NORTH).build();

		StructureKit.attach(id("stronghold_study"))
				.to(VanillaStructures.STRONGHOLD)
				.add(HOUSE, 1)
				.anchor(Anchor.piece(VanillaPieces.STRONGHOLD_STRAIGHT))
				.chance(0.8).count(1, 3).attempts(16).priority(0)
				.when(Conditions.difficultyAtLeast(Difficulty.EASY))
				.processors(Processors.mossify(0.3))
				.register();

		StructureKitEvents.ROOM_SELECTED.register(sel -> !(sel.tags().contains("treasure") && sel.depth() <= 2));
		StructureKitEvents.STRUCTURE_GENERATED.register(ctx -> {
			if (ctx.structureId().equals(VanillaStructures.IGLOO) && ctx.random(42).nextDouble() < 0.5) ctx.cancel();
			Box spot = new Box(ctx.bounds().maxX() + 2, ctx.bounds().minY(), ctx.bounds().minZ(),
					ctx.bounds().maxX() + 10, ctx.bounds().minY() + 9, ctx.bounds().minZ() + 8);
			if (ctx.isFree(spot)) ctx.addPiece(HOUSE, Rot.NONE, spot.minX(), spot.minY(), spot.minZ());
		});
		StructureKitEvents.PIECE_PLACED.register(ctx -> {
			if (ctx.source() == PieceSource.POOL_ELEMENT && ctx.blueprintId().equals(HOUSE.id())) {
				ctx.world().setBlock(ctx.x() + 4, ctx.y() + 1, ctx.z() + 4, BlockDef.of("minecraft:red_carpet"), false);
			}
		});
	}
}
