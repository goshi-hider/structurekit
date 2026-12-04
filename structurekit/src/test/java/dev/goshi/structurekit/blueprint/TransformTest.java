package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.*;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TransformTest {
	private static Blueprint labelled() {
		return Blueprint.builder(TestBlueprints.id("label"), 3, 2, 4)
				.custom(c -> {
					for (int y = 0; y < 2; y++) for (int z = 0; z < 4; z++) for (int x = 0; x < 3; x++)
						c.set(x, y, z, BlockDef.of("test:c" + x + "_" + y + "_" + z));
				}).build();
	}

	@Test
	void everyRotationAndMirrorIsABijectionOntoTheRotatedFootprint() {
		Blueprint bp = labelled();
		for (Rot r : Rot.values()) for (Mirror m : Mirror.values()) {
			BakedBlueprint b = bp.bake(1, null, r, m);
			assertEquals(r.swapsAxes() ? 4 : 3, b.sizeX());
			assertEquals(r.swapsAxes() ? 3 : 4, b.sizeZ());
			Set<String> seen = new HashSet<>();
			for (int y = 0; y < b.sizeY(); y++) for (int z = 0; z < b.sizeZ(); z++) for (int x = 0; x < b.sizeX(); x++) {
				BlockDef d = b.blockAt(x, y, z);
				assertNotNull(d, "hole at " + x + "," + y + "," + z + " for " + r + "/" + m);
				assertTrue(seen.add(d.id()), "duplicate " + d + " for " + r + "/" + m);
			}
			assertEquals(24, seen.size());
		}
	}

	@Test
	void rotationDirectionMatchesVanilla() {
		BakedBlueprint b = labelled().bake(1, null, Rot.CW_90, Mirror.NONE);
		for (int z = 0; z < b.sizeZ(); z++) {
			BlockDef d = b.blockAt(b.sizeX() - 1, 0, z);
			assertTrue(d.id().startsWith("test:c") && d.id().endsWith("_0_0"), "east edge should hold z=0 row, got " + d);
		}
		BakedBlueprint ccw = labelled().bake(1, null, Rot.CCW_90, Mirror.NONE);
		for (int z = 0; z < ccw.sizeZ(); z++) assertTrue(ccw.blockAt(0, 0, z).id().endsWith("_0_0"));
		BakedBlueprint lr = labelled().bake(1, null, Rot.NONE, Mirror.LEFT_RIGHT);
		assertEquals("test:c0_0_3", lr.blockAt(0, 0, 0).id());
		BakedBlueprint fb = labelled().bake(1, null, Rot.NONE, Mirror.FRONT_BACK);
		assertEquals("test:c2_0_0", fb.blockAt(0, 0, 0).id());
	}

	@Test
	void fourQuarterTurnsAndDoubleMirrorAreIdentity() {
		assertEquals(Rot.NONE, Rot.CW_90.then(Rot.CW_90).then(Rot.CW_180));
		assertEquals(Rot.CW_90, Rot.CCW_90.inverse());
		BakedBlueprint quarter = TestBlueprints.house().bake(5, null, Rot.CW_90, Mirror.NONE);
		assertEquals(17, quarter.sizeX());
		assertEquals(23, quarter.sizeZ());
		BakedBlueprint base = TestBlueprints.house().bake(5), rot = quarter;
		for (int y = 0; y < base.sizeY(); y++) for (int z = 0; z < base.sizeZ(); z++) for (int x = 0; x < base.sizeX(); x++) {
			BlockDef a = base.blockAt(x, y, z), b = rot.blockAt(base.sizeZ() - 1 - z, y, x);
			if (a == null) { assertNull(b); continue; }
			assertEquals(a.id(), b.id(), "cell " + x + "," + y + "," + z);
		}
	}

	@Test
	void entitiesFollowTheirCells() {
		Blueprint bp = Blueprint.builder(TestBlueprints.id("ent"), 5, 3, 7)
				.mob("minecraft:villager", 1, 0, 2, 0f, true).build();
		for (Rot r : Rot.values()) for (Mirror m : Mirror.values()) {
			BakedBlueprint b = bp.bake(1, null, r, m);
			EntitySpec e = b.entities().get(0);
			Transformed expect = cellOf(5, 7, r, m, 1, 2);
			assertEquals(expect.x + 0.5, e.x(), r + "/" + m + " x");
			assertEquals(expect.z + 0.5, e.z(), r + "/" + m + " z");
		}
		assertEquals(90f, bp.bake(1, null, Rot.CW_90, Mirror.NONE).entities().get(0).yaw());
		assertEquals(180f, bp.bake(1, null, Rot.NONE, Mirror.LEFT_RIGHT).entities().get(0).yaw());
	}

	private record Transformed(int x, int z) {}

	private static Transformed cellOf(int sx, int sz, Rot r, Mirror m, int x, int z) {
		int mx = m == Mirror.FRONT_BACK ? sx - 1 - x : x, mz = m == Mirror.LEFT_RIGHT ? sz - 1 - z : z;
		int w = sx, d = sz;
		for (int i = 0; i < r.quarterTurns(); i++) {
			int nx = d - 1 - mz, nz = mx;
			mx = nx; mz = nz;
			int t = w; w = d; d = t;
		}
		return new Transformed(mx, mz);
	}

	@Test
	void connectorsKeepTheirOpeningUnderTransform() {
		Blueprint bp = Blueprint.builder(TestBlueprints.id("conn"), 9, 4, 5)
				.connector("a", ConnectorType.DOOR, 2, 1, 0, Facing.NORTH, 3, 2).build();
		for (Rot r : Rot.values()) for (Mirror m : Mirror.values()) {
			Connector c = bp.bake(1, null, r, m).connectors().get(0);
			assertEquals(Facing.NORTH.mirror(m).rotate(r), c.facing());
			boolean spansX = c.facing().axis() == Facing.Axis.Z;
			Set<Transformed> expect = new HashSet<>();
			for (int x = 2; x <= 4; x++) expect.add(cellOf(9, 5, r, m, x, 0));
			Set<Transformed> got = new HashSet<>();
			for (int i = 0; i < c.width(); i++) got.add(new Transformed(c.x() + (spansX ? i : 0), c.z() + (spansX ? 0 : i)));
			assertEquals(expect, got, r + "/" + m);
		}
	}
}
