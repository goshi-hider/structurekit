package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.*;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClippingTest {
	private static void placeChunked(MapWorld w, BakedBlueprint b, int ox, int oy, int oz) {
		int minCx = Math.floorDiv(ox - 4, 16), maxCx = Math.floorDiv(ox + b.sizeX() + 4, 16);
		int minCz = Math.floorDiv(oz - 4, 16), maxCz = Math.floorDiv(oz + b.sizeZ() + 4, 16);
		List<int[]> chunks = new ArrayList<>();
		for (int cx = minCx; cx <= maxCx; cx++) for (int cz = minCz; cz <= maxCz; cz++) chunks.add(new int[]{cx, cz});
		java.util.Collections.shuffle(chunks, new java.util.Random(42));
		for (int[] c : chunks) BlueprintPlacer.place(w, b, ox, oy, oz, Box.ofChunk(c[0], c[1], 0, 127));
	}

	private static void assertSame(Blueprint bp, int ox, int oy, int oz, Rot rot, Mirror mir) {
		BakedBlueprint b = bp.bake(77, null, rot, mir);
		MapWorld single = new MapWorld(), chunked = new MapWorld();
		BlueprintPlacer.place(single, b, ox, oy, oz, Box.unbounded());
		placeChunked(chunked, b, ox, oy, oz);
		assertTrue(single.blocks.size() > 100, "test blueprint should write a lot");
		assertEquals(single.blocks, chunked.blocks, "blocks differ for " + rot + "/" + mir);
		assertEquals(single.blockEntities, chunked.blockEntities, "block entities differ");
		assertEquals(single.entities.stream().sorted().toList(), chunked.entities.stream().sorted().toList(), "entities differ");
		assertEquals(1, chunked.maxWrites(), "some cell was written more than once across chunk passes");
		assertEquals(1, single.maxWrites());
	}

	@Test
	void blueprintSpanningFourChunksMatchesSinglePassInEveryOrientation() {
		Blueprint bp = TestBlueprints.house();
		for (Rot r : Rot.values()) for (Mirror m : Mirror.values()) assertSame(bp, 8, 64, 9, r, m);
	}

	@Test
	void negativeCoordinatesAlsoWork() {
		assertSame(TestBlueprints.house(), -11, 64, -5, Rot.CW_90, Mirror.FRONT_BACK);
	}

	@Test
	void foundationFillsDownToGroundAndNeverFloats() {
		BakedBlueprint b = TestBlueprints.house().bake(1);
		MapWorld w = new MapWorld();
		BlueprintPlacer.place(w, b, 8, 64, 9, Box.unbounded());
		for (int x = 8; x < 8 + 23; x++) for (int z = 9; z < 9 + 17; z++) {
			if (b.blockAt(x - 8, 0, z - 9) == null) continue;
			for (int y = 63; y > MapWorld.ground(x, z); y--) {
				assertTrue(w.blocks.containsKey(x + "," + y + "," + z), "missing foundation at " + x + "," + y + "," + z);
			}
			assertFalse(w.blocks.containsKey(x + "," + MapWorld.ground(x, z) + "," + z), "foundation must not overwrite ground");
		}
	}

	@Test
	void clearAboveOnlyTouchesCellsTheBlueprintDoesNotWrite() {
		BakedBlueprint b = TestBlueprints.house().bake(1);
		MapWorld w = new MapWorld();
		w.setBlock(2, 64 + 3, 2, BlockDef.of("minecraft:dirt"), false);
		w.setBlock(0, 64 + 14 + 1, 0, BlockDef.of("minecraft:dirt"), false);
		w.setBlock(0, 64 + 14 + 5, 0, BlockDef.of("minecraft:dirt"), false);
		w.writeCount.clear();
		BlueprintPlacer.place(w, b, 0, 64, 0, Box.unbounded());
		assertEquals("minecraft:air", w.blocks.get("0," + (64 + 15) + ",0"));
		assertEquals("minecraft:dirt", w.blocks.get("0," + (64 + 19) + ",0"));
		assertEquals(1, w.maxWrites(), "no cell may be written twice (the pre-placed dirt counts once per write)");
	}

	@Test
	void waterlogModeKeepsWaterAndWaterlogsBlocks() {
		Blueprint.builder(TestBlueprints.id("unused"), 1, 1, 1).build();
		Blueprint wet = Blueprint.builder(TestBlueprints.id("wet"), 1, 2, 1).palette(Palettes.STONE)
				.liquid(LiquidMode.WATERLOG).set(0, 0, 0, Role.STAIR).clear(0, 1, 0, 0, 1, 0).build();
		MapWorld w = new MapWorld();
		BlueprintPlacer.place(w, wet.bake(1), 100, 61, 0, Box.unbounded());
		assertTrue(w.blocks.get("100,61,0").contains("waterlogged=true"), w.blocks.toString());
		assertFalse(w.blocks.containsKey("100,62,0"), "air must not be carved into water in WATERLOG mode");

		Blueprint dry = Blueprint.builder(TestBlueprints.id("dry"), 1, 2, 1).palette(Palettes.STONE)
				.set(0, 0, 0, Role.STAIR).clear(0, 1, 0, 0, 1, 0).build();
		MapWorld w2 = new MapWorld();
		BlueprintPlacer.place(w2, dry.bake(1), 100, 61, 0, Box.unbounded());
		assertFalse(w2.blocks.get("100,61,0").contains("waterlogged"));
		assertEquals("minecraft:air", w2.blocks.get("100,62,0"), "OVERWRITE mode drains the cell");
	}
}
