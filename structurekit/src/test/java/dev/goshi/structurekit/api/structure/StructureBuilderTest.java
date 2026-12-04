package dev.goshi.structurekit.api.structure;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.EntitySpec;
import dev.goshi.structurekit.api.blueprint.LootRef;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.room.Theme;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.structure.LayoutPlanner;
import dev.goshi.structurekit.internal.structure.LootRewriteWorld;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StructureBuilderTest {
	static Identifier id(String p) { return Identifier.fromNamespaceAndPath("test", p); }

	static final Identifier FOREST = Identifier.withDefaultNamespace("is_forest");
	static final Blueprint TOWER = Blueprint.builder(id("tower"), 7, 20, 7).fill(0, 0, 0, 6, 0, 6, Role.FLOOR)
			.chest(3, 1, 3, dev.goshi.structurekit.api.blueprint.Facing.NORTH, LootTables.SIMPLE_DUNGEON).build();
	static final Blueprint SHED = Blueprint.builder(id("shed"), 5, 4, 3).fill(0, 0, 0, 4, 0, 2, Role.FLOOR).build();

	static BlueprintRegistry registry(Blueprint... bps) {
		BlueprintRegistry r = new BlueprintRegistry();
		for (Blueprint b : bps) r.add(b);
		return r;
	}

	static StructureBuilder tower() {
		return new StructureBuilder(id("ruined_tower")).blueprint(TOWER).biomeTags(FOREST);
	}

	static String error(StructureBuilder b, BlueprintRegistry reg) {
		return assertThrows(StructureException.class, () -> b.validate(reg)).getMessage();
	}

	@Test
	void aValidStructure() {
		StructureDefinition d = tower().placement(Placement.randomSpread(28, 9).salt(5).frequency(0.5f))
				.height(HeightRule.surface(-1)).terrain(TerrainAdaptation.BEARD_THIN).avoidWater()
				.spawns(SpawnGroup.MONSTER, SpawnArea.STRUCTURE, s -> s.add("skeleton", 10, 1, 2))
				.validate(registry(TOWER));
		assertEquals(StructureDefinition.LayoutKind.BLUEPRINT, d.layoutKind());
		assertEquals("minecraft:skeleton", d.spawns().get(SpawnGroup.MONSTER).entries().get(0).entityId());
		assertTrue(d.describe().get(0).contains("blueprint test:tower"));
		assertEquals(GenStep.SURFACE_STRUCTURES, d.step());
	}

	@Test
	void errorsNameTheStructureAndTheField() {
		BlueprintRegistry reg = registry(TOWER);
		assertTrue(error(new StructureBuilder(id("a")).biomeTags(FOREST), reg).startsWith("Structure test:a: layout: missing"));
		assertTrue(error(tower().arrangement(Arrangement.builder().add(TOWER, 0, 0, 0).build()), reg).contains("layout: set more than once"));
		assertTrue(error(tower(), registry()).contains("blueprint: blueprint test:tower is not registered"));
		assertTrue(error(new StructureBuilder(id("b")).blueprint(TOWER), reg).contains("Structure test:b: biomes: none selected"));
		assertTrue(error(tower().placement(Placement.randomSpread(10, 10)), reg).contains("placement: separation (10) must be smaller than spacing (10)"));
		assertTrue(error(tower().placement(Placement.randomSpread(10, 2).frequency(0f)), reg).contains("placement: frequency"));
		assertTrue(error(tower().placement(Placement.concentricRings(32, 3, 0)), reg).contains("placement: count"));
		assertTrue(error(tower().height(HeightRule.fixedY(10, 5)), reg).contains("height: maxY (5) < minY (10)"));
		assertTrue(error(tower().spawns(SpawnGroup.MONSTER, SpawnArea.PIECE, s -> s.add("Bad Id!", 1, 1, 1)), reg).contains("spawns MONSTER: invalid entity id"));
		assertTrue(error(tower().spawns(SpawnGroup.MONSTER, SpawnArea.PIECE, s -> s.add("zombie", 1, 3, 2)), reg).contains("group size"));
		assertTrue(error(tower().palette(Palettes.STONE), registry(Blueprint.builder(id("tower"), 3, 3, 3)
				.allowPalettes(Palettes.RUIN).build())).contains("blueprint test:tower is not registered"));
		assertTrue(error(new StructureBuilder(id("c")).biomeTags(FOREST).arrangement(Arrangement.builder().add(TOWER, -1, 0, 0).build()), reg)
				.contains("arrangement part 0: (test:tower) has a negative position"));
		assertThrows(StructureException.class, () -> tower().when(null));
	}

	@Test
	void arrangementRotatesAsOneUnit() {
		StructureDefinition d = new StructureBuilder(id("camp")).biomeTags(FOREST)
				.arrangement(Arrangement.builder().add(TOWER, 0, 0, 0).add(SHED, 9, 0, 2).add(SHED, 1, 0, 9, Rot.CW_90).build())
				.validate(registry(TOWER, SHED));
		LayoutPlanner.Plan base = null;
		for (long seed = 0; seed < 32; seed++) {
			LayoutPlanner.Plan p = LayoutPlanner.plan(d, seed, 4);
			assertEquals(3, p.pieces().size());
			LayoutPlanner.PlannedPiece start = p.pieces().get(0);
			assertEquals(0, start.x());
			assertEquals(0, start.z());
			for (int i = 0; i < 3; i++)
				for (int j = i + 1; j < 3; j++) assertNull(p.pieces().get(i).box().intersection(p.pieces().get(j).box()), "parts must stay apart");
			List<Integer> dist = distances(p);
			if (base == null) base = p;
			assertEquals(distances(base), dist, "rotation must not change the arrangement's shape (seed " + seed + ")");
			assertEquals(start.rot(), p.pieces().get(1).rot(), "parts without own rotation turn with the arrangement");
			assertEquals(start.rot().then(Rot.CW_90), p.pieces().get(2).rot());
		}
	}

	static List<Integer> distances(LayoutPlanner.Plan p) {
		List<Integer> out = new ArrayList<>();
		for (int i = 0; i < p.pieces().size(); i++) {
			for (int j = i + 1; j < p.pieces().size(); j++) {
				Box a = p.pieces().get(i).box(), b = p.pieces().get(j).box();
				int dx = (a.minX() + a.maxX()) - (b.minX() + b.maxX()), dz = (a.minZ() + a.maxZ()) - (b.minZ() + b.maxZ());
				out.add(dx * dx + dz * dz);
			}
		}
		out.sort(null);
		return out;
	}

	@Test
	void planIsDeterministicAndUsesAllRotations() {
		StructureDefinition d = tower().validate(registry(TOWER));
		java.util.Set<Rot> seen = java.util.EnumSet.noneOf(Rot.class);
		for (long seed = 0; seed < 64; seed++) {
			assertEquals(LayoutPlanner.plan(d, seed, 4), LayoutPlanner.plan(d, seed, 4));
			seen.add(LayoutPlanner.plan(d, seed, 4).pieces().get(0).rot());
		}
		assertEquals(4, seen.size());
		StructureDefinition fixed = tower().randomRotation(false).validate(registry(TOWER));
		assertEquals(Rot.NONE, LayoutPlanner.plan(fixed, 99, 4).pieces().get(0).rot());
	}

	@Test
	void themeLayoutsPlanEveryRoom() {
		Theme theme = dev.goshi.structurekit.api.room.Theme.builder(id("t"))
				.start(dev.goshi.structurekit.api.room.RoomGeneratorTestAccess.entry())
				.room(dev.goshi.structurekit.api.room.RoomGeneratorTestAccess.hall())
				.rooms(3, 5).build();
		BlueprintRegistry reg = registry(dev.goshi.structurekit.api.room.RoomGeneratorTestAccess.entry(), dev.goshi.structurekit.api.room.RoomGeneratorTestAccess.hall());
		StructureDefinition d = new StructureBuilder(id("dungeon")).theme(theme).biomeTags(FOREST).height(HeightRule.fixedY(-30, 10))
				.step(GenStep.UNDERGROUND_STRUCTURES).validate(reg);
		LayoutPlanner.Plan p = LayoutPlanner.plan(d, 7, 8);
		assertNotNull(p.rooms());
		assertEquals(p.rooms().rooms().size(), p.pieces().size());
		assertThrows(StructureException.class, () -> new StructureBuilder(id("d2")).theme(theme).biomeTags(FOREST).validate(registry()));
	}

	@Test
	void lootHooksRewriteContainers() {
		List<String> seen = new ArrayList<>();
		BlockWorld sink = new BlockWorld() {
			public int minY() { return -64; }
			public int maxYExclusive() { return 320; }
			public boolean isAir(int x, int y, int z) { return true; }
			public boolean isLiquid(int x, int y, int z) { return false; }
			public boolean isSolidGround(int x, int y, int z) { return false; }
			public void setBlock(int x, int y, int z, BlockDef def, boolean w) {}
			public void setBlockEntity(int x, int y, int z, BlockEntityData d, long s) { if (d instanceof BlockEntityData.Loot l) seen.add(l.lootTable()); }
			public void addEntity(EntitySpec s, double x, double y, double z, float yaw) {}
		};
		LootRef custom = LootTables.of("test:chests/tower");
		BlockWorld w = new LootRewriteWorld(sink, TOWER.id(), List.of(LootHook.replace(LootTables.SIMPLE_DUNGEON, custom), (bp, cur) -> null));
		dev.goshi.structurekit.api.blueprint.BlueprintPlacer.place(w, TOWER.bake(1), 0, 0, 0, Box.unbounded());
		assertEquals(List.of("test:chests/tower"), seen);
	}
}
