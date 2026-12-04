package dev.goshi.structurekit.api.event;

import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintPlacer;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.blueprint.MapWorld;
import dev.goshi.structurekit.internal.event.PieceEvents;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.preset.DungeonSmall;
import dev.goshi.structurekit.api.room.RoomLayout;
import dev.goshi.structurekit.api.room.Theme;
import dev.goshi.structurekit.internal.room.RoomGenerator;
import dev.goshi.structurekit.internal.structure.LayoutPlanner;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EventTest {
	static final Theme THEME = DungeonSmall.theme(Identifier.fromNamespaceAndPath("test", "evt"));

	@Test
	void roomFilterVetoesAndStaysDeterministic() {
		RoomSelected noCells = s -> !s.tags().contains("cells");
		for (long seed = 0; seed < 40; seed++) {
			RoomLayout l = RoomGenerator.generate(THEME, seed, 32, noCells);
			assertEquals(0, l.countTag("cells"));
			assertEquals(l.describe(), RoomGenerator.generate(THEME, seed, 32, noCells).describe());
		}
		RoomLayout vetoAll = RoomGenerator.generate(THEME, 1, 2, s -> !s.start());
		assertTrue(vetoAll.fallback());
	}

	@Test
	void layoutRotationKeepsPiecesApartAndTurnsThem() {
		LayoutPlanner.Plan plan = LayoutPlanner.plan(RoomGenerator.generate(THEME, 5, 32, null), 5);
		for (Rot r : Rot.values()) {
			LayoutPlanner.Plan p = LayoutPlanner.rotate(plan, r);
			assertEquals(plan.pieces().size(), p.pieces().size());
			assertEquals(0, p.pieces().get(0).x());
			assertEquals(0, p.pieces().get(0).z());
			for (int i = 0; i < p.pieces().size(); i++) {
				assertEquals(plan.pieces().get(i).rot().then(r), p.pieces().get(i).rot());
				for (int j = i + 1; j < p.pieces().size(); j++) {
					boolean before = plan.pieces().get(i).box().intersection(plan.pieces().get(j).box()) != null;
					boolean after = p.pieces().get(i).box().intersection(p.pieces().get(j).box()) != null;
					assertEquals(before, after, "overlap changed by rotation " + r);
				}
			}
		}
	}

	static final Identifier DECORATED = Identifier.fromNamespaceAndPath("test", "evt_decorated");

	static {
		StructureKitEvents.PIECE_PLACED.register(ctx -> {
			if (!ctx.blueprintId().equals(DECORATED)) return;
			Box b = ctx.pieceBounds();
			int px = b.minX() + (int) Math.floorMod(ctx.seed(), (long) (b.maxX() - b.minX() + 1));
			for (int y = b.minY(); y <= b.maxY(); y++) ctx.world().setBlock(px, y, b.minZ() + 1, BlockDef.of("minecraft:glowstone"), false);
			ctx.world().setBlock(b.maxX() + 50, b.minY(), b.minZ(), BlockDef.of("minecraft:bedrock"), false);
		});
	}

	@Test
	void piecePlacedListenersAreChunkOrderIndependentAndClipped() {
		Blueprint bp = Blueprint.builder(DECORATED, 40, 4, 40).fill(0, 0, 0, 39, 0, 39, Role.FLOOR).build();
		BakedBlueprint baked = bp.bake(9);
		int ox = 5, oy = 10, oz = -7;
		Box bounds = BlueprintPlacer.affectedBox(baked, ox, oy, oz);

		MapWorld single = new MapWorld();
		BlueprintPlacer.place(single, baked, ox, oy, oz, Box.unbounded());
		PieceEvents.placed(DECORATED, PieceSource.COMMAND, null, null, null, ox, oy, oz, Rot.NONE, Mirror.NONE, 9, bounds, Box.unbounded(), single, null);

		MapWorld chunked = new MapWorld();
		List<int[]> chunks = new ArrayList<>();
		for (int cx = bounds.minX() >> 4; cx <= bounds.maxX() >> 4; cx++)
			for (int cz = bounds.minZ() >> 4; cz <= bounds.maxZ() >> 4; cz++) chunks.add(new int[]{cx, cz});
		Collections.reverse(chunks);
		for (int[] c : chunks) {
			Box chunk = Box.ofChunk(c[0], c[1], 0, 127);
			BlueprintPlacer.place(chunked, baked, ox, oy, oz, chunk);
			PieceEvents.placed(DECORATED, PieceSource.STRUCTURE, null, null, null, ox, oy, oz, Rot.NONE, Mirror.NONE, 9, bounds, chunk, chunked, null);
		}
		assertEquals(single.blocks, chunked.blocks);
		assertTrue(single.blocks.containsValue("minecraft:glowstone"));
		assertFalse(single.blocks.containsValue("minecraft:bedrock"), "writes outside the piece are dropped");
	}

	@Test
	void structureContextValidatesAndCancels() {
		Blueprint bp = Blueprint.builder(Identifier.fromNamespaceAndPath("test", "evt_box"), 3, 3, 3).fill(0, 0, 0, 2, 0, 2, Role.FLOOR).build();
		Box reach = new Box(-100, -64, -100, 100, 300, 100);
		StructureGeneratedContext ctx = new StructureGeneratedContext(Identifier.withDefaultNamespace("igloo"), Identifier.withDefaultNamespace("overworld"),
				0, 0, new Box(0, 60, 0, 10, 70, 10), List.of(new StructureGeneratedContext.PieceInfo("minecraft:iglu", new Box(0, 60, 0, 10, 70, 10), null, null)),
				42, reach, id -> id.equals(bp.id()));
		assertFalse(ctx.isFree(new Box(5, 65, 5, 6, 66, 6)));
		assertTrue(ctx.isFree(new Box(20, 65, 20, 22, 66, 22)));
		ctx.addPiece(bp, Rot.NONE, 20, 64, 20);
		assertEquals(1, ctx.addedPieces().size());
		assertFalse(ctx.isFree(new Box(20, 64, 20, 21, 65, 21)));
		assertThrows(IllegalArgumentException.class, () -> ctx.addPiece(bp, Rot.NONE, 500, 64, 0));
		Blueprint other = Blueprint.builder(Identifier.fromNamespaceAndPath("test", "unregistered"), 1, 1, 1).fill(0, 0, 0, 0, 0, 0, Role.FLOOR).build();
		assertThrows(IllegalArgumentException.class, () -> ctx.addPiece(other, Rot.NONE, 30, 64, 30));
		assertEquals(ctx.random(7).nextLong(), ctx.random(7).nextLong());
		assertFalse(ctx.isCancelled());
		ctx.cancel();
		assertTrue(ctx.isCancelled());
	}
}
