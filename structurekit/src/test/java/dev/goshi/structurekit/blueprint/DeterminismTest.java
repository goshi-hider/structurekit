package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeterminismTest {
	private static String dump(BakedBlueprint b) { return String.join("\n", AsciiPreview.render(b)); }

	@Test
	void sameSeedGivesIdenticalOutputEvenWithoutCache() {
		String a = dump(TestBlueprints.decorated().bake(1234L));
		String b = dump(TestBlueprints.decorated().bake(1234L));
		assertEquals(a, b);
		assertEquals(dump(TestBlueprints.house().bake(9L, null, Rot.CW_180, Mirror.LEFT_RIGHT)),
				dump(TestBlueprints.house().bake(9L, null, Rot.CW_180, Mirror.LEFT_RIGHT)));
	}

	@Test
	void differentSeedsVaryRandomizedContent() {
		assertNotEquals(dump(TestBlueprints.decorated().bake(1L)), dump(TestBlueprints.decorated().bake(2L)));
	}

	@Test
	void cacheReturnsSameInstanceForSameInputs() {
		Blueprint bp = TestBlueprints.decorated();
		assertSame(bp.bake(5L), bp.bake(5L));
		assertTrue(bp.bake(5L) != bp.bake(6L));
	}

	@Test
	void paletteVariantChoiceDependsOnPositionNotOnCallOrder() {
		Blueprint fwd = Blueprint.builder(TestBlueprints.id("fwd"), 8, 1, 8).palette(Palettes.RUIN)
				.custom(c -> { for (int z = 0; z < 8; z++) for (int x = 0; x < 8; x++) c.set(x, 0, z, Role.WALL); }).build();
		Blueprint rev = Blueprint.builder(TestBlueprints.id("fwd"), 8, 1, 8).palette(Palettes.RUIN)
				.custom(c -> { for (int z = 7; z >= 0; z--) for (int x = 7; x >= 0; x--) c.set(x, 0, z, Role.WALL); }).build();
		assertEquals(dump(fwd.bake(3L)), dump(rev.bake(3L)));
		assertTrue(dump(fwd.bake(3L)).contains("mossy") || dump(fwd.bake(3L)).contains("cracked"), "ruin palette should vary");
	}

	@Test
	void skRandomIsStableAcrossJvms() {
		SkRandom r = new SkRandom(0);
		assertEquals(0xE220A8397B1DCDAFL, r.nextLong());
		assertEquals(0x6E789E6AA1B965F4L, r.nextLong());
		assertEquals(SkRandom.hash(1, 2, 3, 4, 5), SkRandom.hash(1, 2, 3, 4, 5));
		assertNotEquals(SkRandom.hash(1, 2, 3, 4, 5), SkRandom.hash(1, 2, 3, 4, 6));
	}

	@Test
	void rotatedBakesShareTheSameContent() {
		java.util.function.Function<BakedBlueprint, java.util.Map<String, Integer>> hist = b -> {
			java.util.Map<String, Integer> m = new java.util.TreeMap<>();
			for (int y = 0; y < b.sizeY(); y++) for (int z = 0; z < b.sizeZ(); z++) for (int x = 0; x < b.sizeX(); x++) {
				BlockDef d = b.blockAt(x, y, z);
				if (d != null) m.merge(d.id(), 1, Integer::sum);
			}
			return m;
		};
		Blueprint bp = TestBlueprints.decorated();
		assertEquals(hist.apply(bp.bake(8L)), hist.apply(bp.bake(8L, null, Rot.CCW_90, Mirror.FRONT_BACK)));
	}
}
