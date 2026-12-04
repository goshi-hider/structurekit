package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.*;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ConnectorMatcherTest {
	private static final Blueprint A = Blueprint.builder(TestBlueprints.id("ca"), 7, 4, 5)
			.fill(0, 0, 0, 6, 0, 4, Role.FLOOR)
			.connector("n", ConnectorType.DOOR, 2, 0, 0, Facing.NORTH, 3, 2).build();
	private static final Blueprint B = Blueprint.builder(TestBlueprints.id("cb"), 9, 3, 6)
			.fill(0, 0, 0, 8, 0, 5, Role.FLOOR)
			.connector("s", ConnectorType.DOOR, 4, 0, 5, Facing.SOUTH, 3, 2).build();

	private static Set<List<Integer>> asSet(List<int[]> cells, int dx, int dy, int dz) {
		Set<List<Integer>> s = new HashSet<>();
		for (int[] c : cells) s.add(List.of(c[0] + dx, c[1] + dy, c[2] + dz));
		return s;
	}

	@Test
	void joinedBlueprintsMeetAtTheirOpeningsInEveryOrientationCombination() {
		int joins = 0;
		for (Rot ra : Rot.values()) for (Mirror ma : Mirror.values()) {
			BakedBlueprint a = A.bake(1, null, ra, ma);
			Connector ca = a.connectors().get(0);
			int aox = 100, aoy = 64, aoz = -40;
			Facing need = ca.facing().opposite();
			List<ConnectorMatcher.Orientation> options = ConnectorMatcher.orientationsFacing(B.connectors().get(0), need);
			assertEquals(2, options.size(), "one plain and one mirrored orientation per target");
			assertEquals(Mirror.NONE, options.get(0).mirror());
			for (ConnectorMatcher.Orientation o : options) {
				BakedBlueprint b = B.bake(1, null, o.rot(), o.mirror());
				Connector cb = b.connectors().get(0);
				assertTrue(ConnectorMatcher.compatible(ca, cb), ra + "/" + ma + " vs " + o);
				int[] origin = ConnectorMatcher.alignOrigin(aox, aoy, aoz, ca, cb);
				assertEquals(asSet(ConnectorMatcher.openingCells(aox, aoy, aoz, ca), ca.facing().dx(), ca.facing().dy(), ca.facing().dz()),
						asSet(ConnectorMatcher.openingCells(origin[0], origin[1], origin[2], cb), 0, 0, 0), ra + "/" + ma + " vs " + o);
				boolean disjoint = aox + a.sizeX() - 1 < origin[0] || origin[0] + b.sizeX() - 1 < aox
						|| aoz + a.sizeZ() - 1 < origin[2] || origin[2] + b.sizeZ() - 1 < aoz;
				assertTrue(disjoint, "bodies overlap for " + ra + "/" + ma + " vs " + o);
				joins++;
			}
		}
		assertEquals(24, joins);
	}

	@Test
	void typeSizeAndFacingRules() {
		Connector door = new Connector("d", ConnectorType.DOOR, 0, 0, 0, Facing.NORTH, 1, 2);
		Connector doorS = new Connector("d2", ConnectorType.DOOR, 0, 0, 0, Facing.SOUTH, 1, 2);
		assertTrue(ConnectorMatcher.compatible(door, doorS));
		assertFalse(ConnectorMatcher.compatible(door, door), "must face each other");
		assertFalse(ConnectorMatcher.compatible(door, new Connector("w", ConnectorType.DOOR, 0, 0, 0, Facing.SOUTH, 2, 2)), "size must match");
		Connector corridorS = new Connector("c", ConnectorType.CORRIDOR, 0, 0, 0, Facing.SOUTH, 1, 2);
		assertFalse(ConnectorMatcher.compatible(door, corridorS));
		ConnectorType.allowPair(ConnectorType.DOOR, ConnectorType.CORRIDOR);
		assertTrue(ConnectorMatcher.compatible(door, corridorS), "allowPair makes it compatible");
		assertTrue(ConnectorMatcher.compatible(corridorS, new Connector("n", ConnectorType.DOOR, 0, 0, 0, Facing.NORTH, 1, 2)), "pairs are symmetric");
		assertThrows(IllegalArgumentException.class, () -> ConnectorMatcher.alignOrigin(0, 0, 0, door, door));
		ConnectorType custom = ConnectorType.of("modded:pipe");
		assertTrue(custom.compatibleWith(ConnectorType.of("modded:pipe")));
		assertFalse(custom.compatibleWith(ConnectorType.BRIDGE));
	}
}
