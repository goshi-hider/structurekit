package dev.goshi.structurekit.piece;

import dev.goshi.structurekit.api.blueprint.*;
import dev.goshi.structurekit.blueprint.MapWorldAccess;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.piece.*;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PieceTest {
	static final class MapData implements DataSink, DataSource {
		final Map<String, Object> m = new HashMap<>();
		public void putString(String k, String v) { m.put(k, v); }
		public void putInt(String k, int v) { m.put(k, v); }
		public void putLong(String k, long v) { m.put(k, v); }
		public boolean has(String k) { return m.containsKey(k); }
		public String getString(String k) { return (String) m.get(k); }
		public int getInt(String k) { return (Integer) m.get(k); }
		public long getLong(String k) { return (Long) m.get(k); }
	}

	private static Identifier id(String p) { return Identifier.fromNamespaceAndPath("test", p); }

	private static Blueprint house() {
		return Blueprint.builder(id("p_house"), 11, 10, 9).palette(Palettes.VILLAGE_PLAINS)
				.foundation(Role.FOUNDATION, 5).clearAbove(2)
				.floor(0, 0, 0, 10, 8, Role.FLOOR).walls(0, 1, 0, 10, 4, 8, Role.WALL)
				.roof(RoofStyle.GABLED, 0, 5, 0, 10, 8, Role.WALL)
				.chest(2, 1, 2, Facing.EAST, LootTables.VILLAGE_HOUSE).mob("minecraft:villager", 4, 1, 4, 90f, true).build();
	}

	@Test
	void roundTripPreservesEverythingForEveryOrientation() {
		Blueprint bp = house();
		for (Rot r : Rot.values()) for (Mirror m : Mirror.values()) {
			PieceData original = PieceData.create(bp.bake(0xCAFEBABEL, Palettes.RUIN, r, m), -37, 70, 1234);
			MapData tag = new MapData();
			original.write(tag);
			List<String> warnings = new ArrayList<>();
			assertEquals(original, PieceData.read(tag, warnings));
			assertEquals(List.of(), warnings);
		}
	}

	@Test
	void defaultPaletteIsNotStoredButAnExplicitOneIs() {
		Blueprint bp = house();
		MapData a = new MapData(), b = new MapData();
		PieceData.create(bp.bake(1), 0, 0, 0).write(a);
		PieceData.create(bp.bake(1, Palettes.NETHER, Rot.NONE, Mirror.NONE), 0, 0, 0).write(b);
		assertFalse(a.has("sk_pal"));
		assertEquals("structurekit:nether", b.getString("sk_pal"));
	}

	@Test
	void boundsCoverFoundationAndClearedHeight() {
		BakedBlueprint baked = house().bake(1);
		Box b = PieceData.create(baked, 10, 70, 20).bounds();
		assertEquals(new Box(10, 65, 20, 20, 70 + 9 + 2, 28), b);
	}

	@Test
	void readIsTolerantAndNeverThrows() {
		List<String> w = new ArrayList<>();
		assertNull(PieceData.read(new MapData(), w), "no id => unusable");
		assertFalse(w.isEmpty());

		MapData t = new MapData();
		PieceData.create(house().bake(1), 1, 2, 3).write(t);
		t.m.put("sk_rot", "SIDEWAYS");
		t.m.put("sk_mir", "WIGGLE");
		t.m.put("sk_v", 99);
		List<String> w2 = new ArrayList<>();
		PieceData d = PieceData.read(t, w2);
		assertNotNull(d);
		assertEquals(Rot.NONE, d.rot());
		assertEquals(Mirror.NONE, d.mirror());
		assertEquals(3, w2.size(), w2.toString());

		MapData noBounds = new MapData();
		PieceData.create(house().bake(1), 1, 2, 3).write(noBounds);
		noBounds.m.remove("sk_bb3");
		List<String> w3 = new ArrayList<>();
		PieceData nb = PieceData.read(noBounds, w3);
		assertEquals(new Box(1, 2, 3, 1, 2, 3), nb.bounds(), "degenerate bounds: places nothing outside one cell");
		assertFalse(w3.isEmpty());

		MapData bad = new MapData();
		bad.m.put("sk_bp", "no_colon_but_ok");
		assertNotNull(PieceData.read(bad, new ArrayList<>()), "namespace defaults to minecraft");
		bad.m.put("sk_bp", ":");
		assertNull(PieceData.read(bad, new ArrayList<>()));
		MapData wrongType = new MapData();
		wrongType.m.put("sk_bp", 42);
		List<String> w4 = new ArrayList<>();
		assertNull(PieceData.read(wrongType, w4));
		assertTrue(w4.get(0).contains("corrupt"), w4.toString());
	}

	@Test
	void missingBlueprintGivesUnresolvedAndPreservesTheSavedData() {
		BlueprintRegistry present = new BlueprintRegistry();
		present.add(house());
		PieceData data = PieceData.create(house().bake(5, null, Rot.CW_90, Mirror.FRONT_BACK), 3, 64, 3);
		MapData saved = new MapData();
		data.write(saved);

		BlueprintRegistry modRemoved = new BlueprintRegistry();
		PieceData loaded = PieceData.read(saved, new ArrayList<>());
		PieceResolver.Resolution res = PieceResolver.resolve(loaded, modRemoved);
		assertTrue(res instanceof PieceResolver.Unresolved u && u.reason().contains("test:p_house") && u.reason().contains("not registered"), String.valueOf(res));

		MapData resaved = new MapData();
		loaded.write(resaved);
		assertEquals(saved.m, resaved.m, "an unresolved piece must re-save byte-for-byte so re-adding the mod restores it");

		PieceResolver.Resolution back = PieceResolver.resolve(loaded, present);
		assertTrue(back instanceof PieceResolver.Resolved);
	}

	@Test
	void resolutionRebuildsTheSameBlocksAsTheOriginalBake() {
		BlueprintRegistry reg = new BlueprintRegistry();
		Blueprint bp = reg.add(house());
		BakedBlueprint original = bp.bake(99L, Palettes.RUIN, Rot.CCW_90, Mirror.LEFT_RIGHT);
		PieceData data = PieceData.create(original, 0, 64, 0);
		PieceResolver.Resolved r = (PieceResolver.Resolved) PieceResolver.resolve(data, reg);
		assertEquals(String.join("\n", AsciiPreview.render(original)), String.join("\n", AsciiPreview.render(r.baked())));
		assertEquals(List.of(), r.warnings());
	}

	@Test
	void unknownPaletteWarnsAndFallsBackToTheDefault() {
		BlueprintRegistry reg = new BlueprintRegistry();
		reg.add(house());
		PieceData d = PieceData.create(house().bake(1), 0, 64, 0);
		PieceData withBadPalette = new PieceData(d.blueprintId(), d.x(), d.y(), d.z(), d.rot(), d.mirror(), d.seed(), id("gone_palette"), d.bounds(), d.sizeX(), d.sizeY(), d.sizeZ());
		PieceResolver.Resolved r = (PieceResolver.Resolved) PieceResolver.resolve(withBadPalette, reg);
		assertEquals(Palettes.VILLAGE_PLAINS, r.baked().palette());
		assertTrue(r.warnings().get(0).contains("test:gone_palette"), r.warnings().toString());
	}

	@Test
	void aBlueprintThatFailsToBuildForThisSeedIsUnresolvedNotAnException() {
		BlueprintRegistry reg = new BlueprintRegistry();
		reg.add(Blueprint.builder(id("flaky"), 3, 3, 3).custom(c -> {
			if (c.seed() == 13) throw new IllegalStateException("boom");
			c.set(0, 0, 0, Role.WALL);
		}).build());
		PieceData d = new PieceData(id("flaky"), 0, 0, 0, Rot.NONE, Mirror.NONE, 13, null, new Box(0, 0, 0, 2, 2, 2), 3, 3, 3);
		PieceResolver.Resolution res = PieceResolver.resolve(d, reg);
		assertTrue(res instanceof PieceResolver.Unresolved u && u.reason().contains("boom"), String.valueOf(res));
	}

	@Test
	void sizeChangeWarnsAndPlacementStaysInsideSavedBounds() {
		BlueprintRegistry reg = new BlueprintRegistry();
		Blueprint grown = reg.add(Blueprint.builder(id("grew"), 12, 4, 12).fill(0, 0, 0, 11, 3, 11, Role.WALL).build());
		PieceData d = new PieceData(id("grew"), 10, 64, 10, Rot.NONE, Mirror.NONE, 1, null, new Box(10, 64, 10, 15, 67, 15), 6, 4, 6);
		PieceResolver.Resolved r = (PieceResolver.Resolved) PieceResolver.resolve(d, reg);
		assertTrue(r.warnings().get(0).contains("changed size"), r.warnings().toString());
		MapWorldAccess w = new MapWorldAccess();
		for (int cx = 0; cx <= 2; cx++) for (int cz = 0; cz <= 2; cz++) PieceResolver.place(w, d, r, Box.ofChunk(cx, cz, 0, 127));
		assertEquals(6 * 4 * 6, w.world.blocks.size());
		for (String k : w.world.blocks.keySet()) {
			String[] p = k.split(",");
			assertTrue(d.bounds().contains(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])), "wrote outside saved bounds: " + k);
		}
	}

	@Test
	void chunkByChunkPiecePlacementMatchesASinglePassAndStaysInBounds() {
		BlueprintRegistry reg = new BlueprintRegistry();
		Blueprint bp = reg.add(house());
		for (Rot r : Rot.values()) {
			BakedBlueprint baked = bp.bake(7L, null, r, Mirror.NONE);
			PieceData d = PieceData.create(baked, 12, 64, 13);
			PieceResolver.Resolved res = (PieceResolver.Resolved) PieceResolver.resolve(d, reg);

			MapWorldAccess single = new MapWorldAccess(), chunked = new MapWorldAccess();
			BlueprintPlacer.place(single, baked, 12, 64, 13, Box.unbounded());
			List<int[]> chunks = new ArrayList<>();
			for (int cx = -1; cx <= 3; cx++) for (int cz = -1; cz <= 3; cz++) chunks.add(new int[]{cx, cz});
			java.util.Collections.shuffle(chunks, new java.util.Random(5));
			for (int[] c : chunks) PieceResolver.place(chunked, d, res, Box.ofChunk(c[0], c[1], 0, 127));

			assertEquals(single.world.blocks, chunked.world.blocks, "rot " + r);
			assertEquals(single.world.entities.stream().sorted().toList(), chunked.world.entities.stream().sorted().toList());
			assertEquals(1, chunked.world.maxWrites());
			for (String k : chunked.world.blocks.keySet()) {
				String[] p = k.split(",");
				assertTrue(d.bounds().contains(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])), "outside bounds: " + k);
			}
			boolean foundationBelowBase = chunked.world.blocks.keySet().stream().anyMatch(k -> Integer.parseInt(k.split(",")[1]) < 64);
			assertTrue(foundationBelowBase, "foundation columns must be inside the piece bounds and get placed");
		}
	}
}
