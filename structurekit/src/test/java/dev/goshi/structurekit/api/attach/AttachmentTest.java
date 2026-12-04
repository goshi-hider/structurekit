package dev.goshi.structurekit.api.attach;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Connector;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.attach.AttachmentPlanner;
import dev.goshi.structurekit.internal.attach.AttachmentRegistry;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AttachmentTest {
	static Identifier id(String p) { return Identifier.fromNamespaceAndPath("test", p); }

	static final Blueprint STUDY = Blueprint.builder(id("study"), 7, 5, 7).fill(0, 0, 0, 6, 0, 6, Role.FLOOR)
			.walls(0, 1, 0, 6, 4, 6, Role.WALL).clear(2, 1, 0, 4, 3, 0)
			.connector("door", ConnectorType.CORRIDOR, 2, 1, 0, Facing.NORTH, 3, 3).build();
	static final Blueprint SHED = Blueprint.builder(id("shed"), 5, 4, 5).fill(0, 0, 0, 4, 0, 4, Role.FLOOR).build();
	static final BlueprintRegistry REG = registry(STUDY, SHED);

	static BlueprintRegistry registry(Blueprint... bps) {
		BlueprintRegistry r = new BlueprintRegistry();
		for (Blueprint b : bps) r.add(b);
		return r;
	}

	static final List<AttachmentPlanner.ExistingPiece> PIECES = List.of(
			new AttachmentPlanner.ExistingPiece("minecraft:shs", new Box(0, 30, 0, 4, 34, 30)),
			new AttachmentPlanner.ExistingPiece("minecraft:sh5c", new Box(-5, 30, 31, 9, 40, 41)),
			new AttachmentPlanner.ExistingPiece("minecraft:shs", new Box(10, 30, 34, 40, 34, 38)),
			new AttachmentPlanner.ExistingPiece("minecraft:shli", new Box(-20, 28, 0, -6, 38, 20)));
	static final Box STRUCTURE = new Box(-20, 28, 0, 40, 40, 41);
	static final Box REACH = new Box(-128, -64, -128, 144, 320, 144);

	static final AttachmentPlanner.Env FLAT = new AttachmentPlanner.Env() {
		@Override public int surfaceY(int x, int z) { return 64 + Math.floorMod(x + z, 3); }
		@Override public boolean allowed(Attachment a, int x, int y, int z) { return true; }
	};

	static Attachment study(double chance, int min, int max) {
		return new AttachmentBuilder(id("hidden_study")).to(VanillaStructures.STRONGHOLD).add(STUDY, 1)
				.anchor(Anchor.piece(VanillaPieces.STRONGHOLD_STRAIGHT)).chance(chance).count(min, max).validate(REG);
	}

	static List<AttachmentPlanner.Placement> plan(List<Attachment> a, long seed) {
		return AttachmentPlanner.plan(a, PIECES, STRUCTURE, REACH, seed, FLAT);
	}

	@Test
	void doorwaysOpenIntoTheHostWallAndNothingElseOverlaps() {
		Attachment a = study(1, 2, 3);
		int total = 0;
		for (long seed = 0; seed < 300; seed++) {
			List<AttachmentPlanner.Placement> ps = plan(List.of(a), seed);
			assertTrue(ps.size() <= 3);
			total += ps.size();
			for (int i = 0; i < ps.size(); i++) {
				AttachmentPlanner.Placement p = ps.get(i);
				assertTrue(REACH.contains(p.bounds()));
				for (int j = i + 1; j < ps.size(); j++) assertNull(p.bounds().intersection(ps.get(j).bounds()), "copies overlap");
				Connector c = p.blueprint().connectors(p.rot(), Mirror.NONE).get(0);
				int cx = p.x() + c.x(), cy = p.y() + c.y(), cz = p.z() + c.z();
				AttachmentPlanner.ExistingPiece host = null;
				for (AttachmentPlanner.ExistingPiece e : PIECES) if (e.box().contains(cx, cy, cz)) host = e;
				assertNotNull(host, "the doorway lies in a piece's wall");
				assertEquals("minecraft:shs", host.type(), "only the requested piece types are used");
				assertEquals(host.box().minY() + 1, cy, "doorway bottom is one above the host floor");
				assertFalse(host.box().contains(cx + c.facing().dx() * -1, cy, cz + c.facing().dz() * -1), "the room itself is outside the host");
				assertTrue(host.box().contains(cx + c.facing().dx(), cy, cz + c.facing().dz()), "the doorway leads into the host");
				for (AttachmentPlanner.ExistingPiece e : PIECES) {
					Box i2 = e.box().intersection(p.bounds());
					if (i2 == null) continue;
					int thickness = c.facing().dx() != 0 ? i2.maxX() - i2.minX() : i2.maxZ() - i2.minZ();
					assertEquals(0, thickness, "overlap with a piece is a single wall layer");
				}
			}
			assertEquals(ps, plan(List.of(a), seed), "deterministic");
		}
		assertTrue(total > 300, "most attempts find room: " + total);
	}

	@Test
	void openPiecesAreNotEntered() {
		List<AttachmentPlanner.ExistingPiece> tunnels = List.of(
				new AttachmentPlanner.ExistingPiece(VanillaPieces.MINESHAFT_CORRIDOR, new Box(0, 20, 0, 2, 22, 40)),
				new AttachmentPlanner.ExistingPiece(VanillaPieces.MINESHAFT_CORRIDOR, new Box(3, 20, 41, 40, 22, 43)));
		Attachment cache = new AttachmentBuilder(id("cache")).to(VanillaStructures.MINESHAFT).add(STUDY, 1)
				.anchor(Anchor.openPiece(-1, VanillaPieces.MINESHAFT_CORRIDOR)).count(1, 3).validate(REG);
		int placed = 0;
		for (long seed = 0; seed < 200; seed++) {
			for (AttachmentPlanner.Placement p : AttachmentPlanner.plan(List.of(cache), tunnels, new Box(0, 20, 0, 40, 22, 43), REACH, seed, FLAT)) {
				placed++;
				for (AttachmentPlanner.ExistingPiece e : tunnels) assertNull(e.box().intersection(p.bounds()), "never inside a tunnel");
				Connector c = p.blueprint().connectors(p.rot(), Mirror.NONE).get(0);
				int cx = p.x() + c.x(), cy = p.y() + c.y(), cz = p.z() + c.z();
				boolean opens = false;
				for (AttachmentPlanner.ExistingPiece e : tunnels) {
					if (e.box().contains(cx + c.facing().dx(), cy, cz + c.facing().dz())) {
						opens = true;
						assertEquals(e.box().minY(), cy, "doorway bottom at the tunnel's walking level");
					}
				}
				assertTrue(opens, "the doorway faces straight into a tunnel");
			}
		}
		assertTrue(placed > 150, "placed " + placed);
	}

	@Test
	void chanceCountsAndConditions() {
		int with = 0;
		for (long seed = 0; seed < 1000; seed++) if (!plan(List.of(study(0.3, 1, 1)), seed).isEmpty()) with++;
		assertTrue(with > 230 && with < 370, "about 30% expected: " + with);
		Attachment never = new AttachmentBuilder(id("never")).to(VanillaStructures.STRONGHOLD).add(STUDY, 1).anchor(Anchor.piece())
				.when(Conditions.named("no", ctx -> false)).validate(REG);
		AttachmentPlanner.Env env = new AttachmentPlanner.Env() {
			@Override public int surfaceY(int x, int z) { return 64; }
			@Override public boolean allowed(Attachment a, int x, int y, int z) { return a.condition() == null; }
		};
		for (long seed = 0; seed < 50; seed++) assertTrue(AttachmentPlanner.plan(List.of(never), PIECES, STRUCTURE, REACH, seed, env).isEmpty());
		Attachment noAnchor = new AttachmentBuilder(id("mineshaft_only")).to(VanillaStructures.STRONGHOLD).add(STUDY, 1)
				.anchor(Anchor.piece(VanillaPieces.MINESHAFT_CORRIDOR)).validate(REG);
		assertTrue(plan(List.of(noAnchor), 1).isEmpty(), "no matching piece type, nothing placed");
		assertTrue(plan(List.of(study(1, 0, 0)), 1).isEmpty());
	}

	@Test
	void outsideAndOnTop() {
		Attachment beside = new AttachmentBuilder(id("camp")).to(VanillaStructures.DESERT_PYRAMID).add(SHED, 1).anchor(Anchor.besideOnSurface(3)).validate(REG);
		Attachment top = new AttachmentBuilder(id("roof")).to(VanillaStructures.DESERT_PYRAMID).add(SHED, 1).anchor(Anchor.onTop()).validate(REG);
		for (long seed = 0; seed < 100; seed++) {
			for (AttachmentPlanner.Placement p : plan(List.of(beside, top), seed)) {
				for (AttachmentPlanner.ExistingPiece e : PIECES) assertNull(e.box().intersection(p.bounds()));
				if (p.attachment() == top) {
					assertEquals(STRUCTURE.maxY() + 1, p.y());
				} else {
					assertNull(STRUCTURE.intersection(p.bounds()), "beside means outside the structure box");
					int expected = Integer.MAX_VALUE;
					int sx = p.bounds().maxX() - p.bounds().minX(), sz = p.bounds().maxZ() - p.bounds().minZ();
					for (int[] c : new int[][]{{0, 0}, {sx, 0}, {0, sz}, {sx, sz}}) expected = Math.min(expected, FLAT.surfaceY(p.x() + c[0], p.z() + c[1]));
					assertEquals(expected, p.y(), "stands on the lowest corner of the terrain");
					boolean gap3 = p.bounds().maxX() == STRUCTURE.minX() - 4 || p.bounds().minX() == STRUCTURE.maxX() + 4
							|| p.bounds().maxZ() == STRUCTURE.minZ() - 4 || p.bounds().minZ() == STRUCTURE.maxZ() + 4;
					assertTrue(gap3, "3 blocks of gap");
				}
			}
		}
	}

	@Test
	void earlierAttachmentsClaimSpaceFirst() {
		Attachment a = new AttachmentBuilder(id("a_first")).to(VanillaStructures.STRONGHOLD).add(SHED, 1).anchor(Anchor.onTop()).priority(-1).validate(REG);
		Attachment b = new AttachmentBuilder(id("b_second")).to(VanillaStructures.STRONGHOLD).add(SHED, 1).anchor(Anchor.onTop()).count(16, 16).attempts(256).validate(REG);
		List<Attachment> ordered = new java.util.ArrayList<>(List.of(b, a));
		ordered.sort(AttachmentRegistry.ORDER);
		assertEquals(a, ordered.get(0));
		List<AttachmentPlanner.Placement> ps = plan(ordered, 7);
		assertEquals(a, ps.get(0).attachment());
		for (int i = 0; i < ps.size(); i++) for (int j = i + 1; j < ps.size(); j++) assertNull(ps.get(i).bounds().intersection(ps.get(j).bounds()));
	}

	@Test
	void validationNamesAttachmentAndField() {
		String m = assertThrows(AttachmentException.class, () -> new AttachmentBuilder(id("x")).add(STUDY, 1).validate(REG)).getMessage();
		assertTrue(m.startsWith("Attachment test:x: to: no target"), m);
		m = assertThrows(AttachmentException.class, () -> new AttachmentBuilder(id("x")).to(VanillaStructures.IGLOO).validate(REG)).getMessage();
		assertTrue(m.contains("blueprints: none"), m);
		m = assertThrows(AttachmentException.class, () -> new AttachmentBuilder(id("x")).to(VanillaStructures.IGLOO).add(STUDY, 1).validate(registry())).getMessage();
		assertTrue(m.contains("blueprint test:study is not registered"), m);
		m = assertThrows(AttachmentException.class, () -> new AttachmentBuilder(id("x")).to(VanillaStructures.IGLOO).add(STUDY, 1).chance(0).validate(REG)).getMessage();
		assertTrue(m.contains("chance: must be in (0, 1]"), m);
		m = assertThrows(AttachmentException.class, () -> new AttachmentBuilder(id("x")).to(VanillaStructures.IGLOO).add(STUDY, 1).count(3, 2).validate(REG)).getMessage();
		assertTrue(m.contains("count:"), m);
		m = assertThrows(AttachmentException.class, () -> new AttachmentBuilder(id("x")).to(VanillaStructures.IGLOO).add(STUDY, 1)
				.anchor(Anchor.piece("Not Valid")).validate(REG)).getMessage();
		assertTrue(m.contains("anchor: invalid piece type id"), m);
		assertTrue(study(1, 1, 1).describe().get(1).contains("minecraft:stronghold"));
	}
}
