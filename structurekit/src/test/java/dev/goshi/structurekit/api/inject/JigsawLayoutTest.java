package dev.goshi.structurekit.api.inject;

import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Connector;
import dev.goshi.structurekit.api.blueprint.ConnectorMatcher;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.inject.ElementSpec;
import dev.goshi.structurekit.internal.inject.InjectionPlan;
import dev.goshi.structurekit.internal.inject.JigsawLayout;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JigsawLayoutTest {
	static Identifier id(String p) { return Identifier.fromNamespaceAndPath("test", p); }

	static Blueprint hut(String name) {
		return Blueprint.builder(id(name), 7, 4, 5)
				.fill(0, 0, 0, 6, 0, 4, Role.FLOOR)
				.connector("door", ConnectorType.DOOR, 3, 1, 0, Facing.NORTH, 1, 2)
				.connector("side", ConnectorType.DOOR, 6, 1, 1, Facing.EAST, 3, 2)
				.connector("back", ConnectorType.DOOR, 1, 1, 4, Facing.SOUTH, 2, 2)
				.build();
	}

	private static ElementSpec spec(Blueprint bp, PoolTarget target, java.util.function.Consumer<EntryOptions> o) {
		BlueprintRegistry reg = new BlueprintRegistry();
		reg.add(bp);
		InjectionPlan plan = new InjectionBuilder(id("t")).into(target).add(bp, 1, o).plan(reg);
		return plan.adds().get(target.pool()).get(0).spec();
	}

	@Test
	void attachJigsawMatchesBakedConnectorForEveryRotation() {
		Blueprint bp = hut("hut");
		for (String name : List.of("door", "side", "back")) {
			ElementSpec spec = spec(bp, Pools.of("test:pool", "test:link"), o -> o.attach(name));
			for (Rot rot : Rot.values()) {
				JigsawLayout.Placed j = JigsawLayout.layout(spec, rot).get(0);
				BakedBlueprint baked = bp.bake(1L, null, rot, Mirror.NONE);
				Connector bc = baked.connectors().stream().filter(c -> c.name().equals(name)).findFirst().orElseThrow();

				assertEquals(bc.facing(), j.front(), name + " " + rot);
				assertTrue(ConnectorMatcher.openingCells(0, 0, 0, bc).stream()
								.anyMatch(c -> c[0] == j.x() && c[1] == j.y() && c[2] == j.z()),
						name + " " + rot + ": jigsaw " + j + " not in the baked opening");

				int rx = JigsawLayout.sizeX(spec, rot), rz = JigsawLayout.sizeZ(spec, rot);
				assertEquals(baked.sizeX(), rx);
				assertEquals(baked.sizeZ(), rz);
				int nx = j.x() + j.front().dx(), nz = j.z() + j.front().dz();
				assertTrue(j.x() >= 0 && j.x() < rx && j.z() >= 0 && j.z() < rz, "jigsaw inside");
				assertTrue(nx < 0 || nx >= rx || nz < 0 || nz >= rz, name + " " + rot + ": partner cell must be outside the piece");
				assertEquals(Facing.UP, j.top());
			}
		}
	}

	@Test
	void oddWidthConnectorAttachesAtItsCentre() {
		ElementSpec spec = spec(hut("hut2"), Pools.of("test:pool", "test:link"), o -> o.attach("side"));
		JigsawSpec j = spec.jigsaws().get(0);
		assertEquals(6, j.x());
		assertEquals(1, j.y());
		assertEquals(2, j.z(), "centre of a 3-wide opening starting at z=1");
	}

	@Test
	void bottomCenterAttachStaysOnTheBottomFacingDown() {
		Blueprint bp = hut("hut3");
		ElementSpec spec = spec(bp, OutpostPools.features(), o -> {
		});
		for (Rot rot : Rot.values()) {
			JigsawLayout.Placed j = JigsawLayout.layout(spec, rot).get(0);
			assertEquals(Facing.DOWN, j.front());
			assertEquals(0, j.y());
			assertTrue(j.spec().rollable());
			assertTrue(j.top().horizontal());
			assertTrue(j.x() < JigsawLayout.sizeX(spec, rot) && j.z() < JigsawLayout.sizeZ(spec, rot));
		}
	}

	@Test
	void transformCellAgreesWithBake() {
		Blueprint bp = Blueprint.builder(id("probe"), 5, 2, 3).set(4, 0, 0, Role.ACCENT).build();
		for (Rot rot : Rot.values()) {
			for (Mirror m : Mirror.values()) {
				BakedBlueprint b = bp.bake(0L, null, rot, m);
				int[] c = bp.transformCell(4, 0, 0, rot, m);
				assertNotNull(b.blockAt(c[0], c[1], c[2]), rot + " " + m);
			}
		}
	}
}
