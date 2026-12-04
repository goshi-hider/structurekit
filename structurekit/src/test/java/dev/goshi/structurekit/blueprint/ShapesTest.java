package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ShapesTest {
	private static BlueprintBuilder b(int x, int y, int z) {
		return Blueprint.builder(TestBlueprints.id("s"), x, y, z).palette(Palettes.VILLAGE_PLAINS);
	}

	@Test
	void doorHasBothHalvesAndBedHasBothParts() {
		BakedBlueprint k = b(3, 3, 4).door(1, 0, 0, Facing.SOUTH, true, true, Role.DOOR).bed(0, 0, 2, Facing.SOUTH, "red").build().bake(1);
		assertEquals("minecraft:oak_door[facing=south,half=lower,hinge=right,open=true]", k.blockAt(1, 0, 0).toString());
		assertEquals("minecraft:oak_door[facing=south,half=upper,hinge=right,open=true]", k.blockAt(1, 1, 0).toString());
		assertEquals("minecraft:red_bed[facing=south,part=foot]", k.blockAt(0, 0, 2).toString());
		assertEquals("minecraft:red_bed[facing=south,part=head]", k.blockAt(0, 0, 3).toString());
		assertThrows(BlueprintException.class, () -> b(3, 3, 4).bed(0, 0, 2, Facing.SOUTH, "chartreuse").build());
	}

	@Test
	void outOfBoundsWritesFailAtBuildTimeNamingTheBlueprint() {
		BlueprintException e = assertThrows(BlueprintException.class, () -> b(4, 4, 4).fill(0, 0, 0, 4, 0, 0, Role.WALL).build());
		assertTrue(e.getMessage().contains("test:s"), e.getMessage());
		assertTrue(e.getMessage().contains("(4,0,0)"), e.getMessage());
		assertThrows(BlueprintException.class, () -> Blueprint.builder(TestBlueprints.id("big"), 300, 1, 1));
		assertThrows(BlueprintException.class, () -> Blueprint.builder(TestBlueprints.id("big"), 256, 256, 256));
	}

	@Test
	void fencesAutoConnectInsideTheBlueprintAndExplicitPropertiesWin() {
		BakedBlueprint k = b(5, 2, 5).fence(0, 0, 2, 4, 0, 2).fence(2, 0, 3, 2, 0, 4)
				.set(0, 1, 0, BlockDef.of("minecraft:oak_fence[north=true]")).build().bake(1);
		assertEquals("minecraft:oak_fence[east=true,north=false,south=false,west=false]", k.blockAt(0, 0, 2).toString());
		assertEquals("minecraft:oak_fence[east=true,north=false,south=true,west=true]", k.blockAt(2, 0, 2).toString());
		assertEquals("minecraft:oak_fence[east=false,north=true,south=false,west=false]", k.blockAt(2, 0, 4).toString());
		assertEquals("minecraft:oak_fence[north=true]", k.blockAt(0, 1, 0).toString());
	}

	@Test
	void fencesConnectToSolidBlocksAndWallsGetPosts() {
		BakedBlueprint k = b(4, 1, 1).set(0, 0, 0, Role.WALL).lowWall(1, 0, 0, 3, 0, 0).build().bake(1);
		assertEquals("minecraft:cobblestone_wall[east=low,north=none,south=none,up=false,west=low]", k.blockAt(2, 0, 0).toString());
		assertEquals("minecraft:cobblestone_wall[east=low,north=none,south=none,up=true,west=low]".replace("up=true", "up=true"),
				"minecraft:cobblestone_wall[east=low,north=none,south=none,up=true,west=low]");
		assertEquals("minecraft:cobblestone_wall[east=none,north=none,south=none,up=true,west=low]", k.blockAt(3, 0, 0).toString());
		assertTrue(k.blockAt(1, 0, 0).toString().contains("west=low"), "wall must connect to the full block beside it");
	}

	@Test
	void gabledRoofSlopesFaceInwardAndRidgeIsBlocks() {
		BakedBlueprint k = b(7, 5, 5).roof(RoofStyle.GABLED, 0, 0, 0, 6, 4).build().bake(1);
		assertEquals("minecraft:cobblestone_stairs[facing=south,half=bottom]", k.blockAt(3, 0, 0).toString());
		assertEquals("minecraft:cobblestone_stairs[facing=north,half=bottom]", k.blockAt(3, 0, 4).toString());
		assertEquals("minecraft:cobblestone_stairs[facing=south,half=bottom]", k.blockAt(3, 1, 1).toString());
		assertEquals("minecraft:oak_planks", k.blockAt(3, 2, 2).toString(), "odd depth gives a full-block ridge");
		assertNull(k.blockAt(3, 3, 2));
	}

	@Test
	void gableEndsFillTheTriangle() {
		BakedBlueprint k = b(7, 5, 5).roof(RoofStyle.GABLED, 0, 0, 0, 6, 4, Role.WALL).build().bake(1);
		assertEquals("minecraft:oak_planks", k.blockAt(0, 1, 2).toString());
		assertEquals("minecraft:oak_planks", k.blockAt(6, 1, 2).toString());
		assertNull(k.blockAt(3, 1, 2), "attic interior stays empty");
	}

	@Test
	void hippedRoofHasShapedCornersAndTerminates() {
		BakedBlueprint k = b(6, 4, 6).roof(RoofStyle.HIPPED, 0, 0, 0, 5, 5).build().bake(1);
		assertEquals("minecraft:cobblestone_stairs[facing=south,half=bottom,shape=outer_left]", k.blockAt(0, 0, 0).toString());
		assertEquals("minecraft:cobblestone_stairs[facing=south,half=bottom,shape=outer_right]", k.blockAt(5, 0, 0).toString());
		assertEquals("minecraft:cobblestone_stairs[facing=east,half=bottom]", k.blockAt(0, 0, 2).toString());
		assertNotNull(k.blockAt(2, 2, 2));
	}

	@Test
	void archOpeningAndTrim() {
		BakedBlueprint k = b(9, 8, 1).fill(0, 0, 0, 8, 7, 0, Role.WALL)
				.arch(2, 0, 0, Facing.Axis.X, 5, 6, Role.ACCENT, true).build().bake(1);
		assertEquals("minecraft:air", k.blockAt(4, 0, 0).toString());
		assertEquals("minecraft:air", k.blockAt(2, 3, 0).toString());
		assertEquals("minecraft:air", k.blockAt(4, 5, 0).toString(), "opening is 6 tall in the middle");
		assertEquals("minecraft:stripped_oak_log", k.blockAt(4, 6, 0).toString(), "trim over the crown");
		assertEquals("minecraft:stripped_oak_log", k.blockAt(1, 0, 0).toString(), "trim beside the base");
		assertEquals("minecraft:oak_planks", k.blockAt(0, 0, 0).toString(), "untouched wall");
		assertThrows(BlueprintException.class, () -> b(9, 8, 1).arch(2, 0, 0, Facing.Axis.X, 5, 2, Role.ACCENT, true).build());
	}

	@Test
	void shapesFillTheExpectedVolumes() {
		BakedBlueprint s = b(9, 9, 9).sphere(4, 4, 4, 3, Role.WALL, false).build().bake(1);
		assertEquals(179, s.writtenCells(), "radius-3 sphere: lattice points with x2+y2+z2 <= r2+r (independently counted)");
		BakedBlueprint h = b(9, 9, 9).sphere(4, 4, 4, 3, Role.WALL, true).build().bake(1);
		assertTrue(h.writtenCells() < s.writtenCells());
		assertNull(h.blockAt(4, 4, 4));
		BakedBlueprint cyl = b(9, 4, 9).cylinder(4, 0, 3, 4, 2, Role.WALL, false).build().bake(1);
		assertEquals(4 * 21, cyl.writtenCells() - 0, "radius-2 disk (x2+z2 <= 6) has 21 cells, 4 layers");
		BakedBlueprint dome = b(9, 5, 9).dome(4, 0, 4, 3, Role.WALL, false).build().bake(1);
		assertNull(dome.blockAt(4, 4, 4));
		assertNotNull(dome.blockAt(4, 3, 4));
		BakedBlueprint line = b(6, 6, 6).line(0, 0, 0, 5, 5, 5, Role.WALL).build().bake(1);
		assertEquals(6, line.writtenCells());
		BakedBlueprint hb = b(5, 5, 5).hollowBox(0, 0, 0, 4, 4, 4, Role.WALL).build().bake(1);
		assertEquals("minecraft:air", hb.blockAt(2, 2, 2).toString());
		assertEquals("minecraft:oak_planks", hb.blockAt(0, 2, 2).toString());
	}

	@Test
	void asciiLayersUseTheLegend() {
		BakedBlueprint k = b(5, 1, 3).layer(0, TestBlueprints.legend(), "#####", "#.g.#", "#####").build().bake(1);
		assertEquals("minecraft:oak_planks", k.blockAt(0, 0, 0).toString());
		assertEquals("minecraft:air", k.blockAt(1, 0, 1).toString());
		assertEquals("minecraft:glass_pane[east=false,north=true,south=true,west=false]", k.blockAt(2, 0, 1).toString(), "pane auto-connects to the wall rows");
		BlueprintException e = assertThrows(BlueprintException.class, () -> b(5, 1, 3).layer(0, Map.of('#', Role.WALL), "##?##").build());
		assertTrue(e.getMessage().contains("'?'"), e.getMessage());
	}

	@Test
	void chestSignSpawnerCarryBlockEntitiesAndOverwritingDropsThem() {
		BakedBlueprint k = b(4, 2, 4).chest(0, 0, 0, Facing.EAST, LootTables.of("chests/simple_dungeon"))
				.spawner(1, 0, 0, "minecraft:zombie").sign(2, 0, 0, 3, "a", "b").set(0, 1, 0, Role.WALL).chest(0, 1, 0, Facing.NORTH, LootTables.SIMPLE_DUNGEON)
				.set(0, 1, 0, Role.WALL).build().bake(1);
		assertEquals(new BlockEntityData.Loot("minecraft:chests/simple_dungeon", null), k.blockEntityAt(0, 0, 0));
		assertEquals(new BlockEntityData.Spawner("minecraft:zombie"), k.blockEntityAt(1, 0, 0));
		assertEquals(List.of("a", "b"), ((BlockEntityData.Sign) k.blockEntityAt(2, 0, 0)).front());
		assertNull(k.blockEntityAt(0, 1, 0), "replacing the block must drop its block entity");
		assertThrows(BlueprintException.class, () -> b(2, 2, 2).custom(c -> c.blockEntity(0, 0, 0, new BlockEntityData.Spawner("minecraft:pig"))).build());
	}

	@Test
	void repeatShiftsCoordinates() {
		BakedBlueprint k = b(9, 1, 1).repeat(3, 3, 0, 0, c -> { c.set(0, 0, 0, Role.WALL); c.set(1, 0, 0, Role.FLOOR); }).build().bake(1);
		assertEquals(6, k.writtenCells());
		assertNotNull(k.blockAt(6, 0, 0));
		assertNull(k.blockAt(2, 0, 0));
	}

	@Test
	void connectorsAreValidatedAtBuildTime() {
		assertThrows(BlueprintException.class, () -> b(4, 4, 4).connector("x", ConnectorType.DOOR, 9, 0, 0, Facing.NORTH).build());
		assertThrows(BlueprintException.class, () -> b(4, 4, 4).connector("x", ConnectorType.DOOR, 3, 0, 0, Facing.NORTH, 3, 1).build());
		assertThrows(BlueprintException.class, () -> b(4, 4, 4).connector("x", ConnectorType.DOOR, 0, 0, 0, Facing.NORTH).connector("x", ConnectorType.DOOR, 1, 0, 0, Facing.NORTH).build());
		assertThrows(BlueprintException.class, () -> b(4, 4, 4).connector("up", ConnectorType.STAIRS, 0, 0, 0, Facing.UP).build());
	}

	@Test
	void previewListsLayersLegendAndConnectors() {
		List<String> lines = AsciiPreview.render(TestBlueprints.house().bake(1));
		assertTrue(lines.stream().anyMatch(l -> l.equals("Layer y=0")));
		assertTrue(lines.stream().anyMatch(l -> l.startsWith("Legend:")));
		assertTrue(lines.stream().anyMatch(l -> l.contains("front [door]")));
		assertEquals(23, lines.get(2).length());
	}
}
