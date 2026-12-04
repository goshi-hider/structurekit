package dev.goshi.structurekit.api.room;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Connector;
import dev.goshi.structurekit.api.blueprint.ConnectorMatcher;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.internal.room.RoomGenerator;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static dev.goshi.structurekit.api.room.RoomRules.*;
import static org.junit.jupiter.api.Assertions.*;

class RoomGeneratorTest {
	static Identifier id(String p) { return Identifier.fromNamespaceAndPath("test", p); }

	static final ConnectorType C = ConnectorType.CORRIDOR;

	static Blueprint room(String name, int sx, int sy, int sz) {
		return Blueprint.builder(id(name), sx, sy, sz).fill(0, 0, 0, sx - 1, 0, sz - 1, Role.FLOOR)
				.connector("n", C, sx / 2, 1, 0, Facing.NORTH, 1, 2).build();
	}

	static final Blueprint ENTRY = Blueprint.builder(id("entry"), 7, 5, 7).fill(0, 0, 0, 6, 0, 6, Role.FLOOR)
			.connector("s", C, 3, 1, 6, Facing.SOUTH, 1, 2).connector("e", C, 6, 1, 3, Facing.EAST, 1, 2).build();
	static final Blueprint HALL = Blueprint.builder(id("hall"), 5, 4, 9).fill(0, 0, 0, 4, 0, 8, Role.FLOOR)
			.connector("a", C, 2, 1, 0, Facing.NORTH, 1, 2).connector("b", C, 2, 1, 8, Facing.SOUTH, 1, 2).build();
	static final Blueprint CROSS = Blueprint.builder(id("cross"), 9, 4, 9).fill(0, 0, 0, 8, 0, 8, Role.FLOOR)
			.connector("n", C, 4, 1, 0, Facing.NORTH, 1, 2).connector("s", C, 4, 1, 8, Facing.SOUTH, 1, 2)
			.connector("e", C, 8, 1, 4, Facing.EAST, 1, 2).connector("w", C, 0, 1, 4, Facing.WEST, 1, 2).build();
	static final Blueprint STAIRS = Blueprint.builder(id("stairs"), 5, 9, 9).fill(0, 0, 0, 4, 0, 8, Role.FLOOR)
			.connector("low", C, 2, 1, 0, Facing.NORTH, 1, 2).connector("high", C, 2, 5, 8, Facing.SOUTH, 1, 2).build();
	static final Blueprint BOSS = room("boss", 11, 6, 11);
	static final Blueprint TREASURE = room("treasure", 5, 4, 5);
	static final Blueprint CAP = room("cap", 3, 3, 1);

	static Theme dungeon() {
		return Theme.builder(id("dungeon"))
				.start(ENTRY)
				.room(HALL, weight(5), tags("corridor"))
				.room(CROSS, weight(3), tags("junction"))
				.room(STAIRS, weight(1), tags("stairs"))
				.room(TREASURE, weight(1), tags("treasure"), max(3))
				.room(BOSS, weight(1), tags("boss"))
				.required(tag("boss"), exactly(1))
				.required(tag("treasure"), atLeast(1))
				.rooms(8, 24).maxDepth(10).maxBranching(3)
				.verticalRange(-8, 12)
				.capDeadEnds(CAP)
				.retryBudget(16)
				.build();
	}

	static Connector conn(RoomLayout.PlacedRoom r, String name) {
		for (Connector c : r.blueprint().connectors(r.rotation(), Mirror.NONE)) {
			if (c.name().equals(name)) return new Connector(c.name(), c.type(), c.x() + r.x(), c.y() + r.y(), c.z() + r.z(), c.facing(), c.width(), c.height());
		}
		throw new AssertionError("no connector " + name);
	}

	static void checkInvariants(Theme t, RoomLayout l) {
		List<RoomLayout.PlacedRoom> rooms = l.rooms();
		assertFalse(rooms.isEmpty());
		assertEquals(0, rooms.get(0).x());
		assertEquals(-1, rooms.get(0).parent());
		for (int i = 0; i < rooms.size(); i++) {
			assertEquals(i, rooms.get(i).index());
			Box a = rooms.get(i).box();
			for (int j = i + 1; j < rooms.size(); j++) {
				int fi = i, fj = j;
				assertNull(a.intersection(rooms.get(j).box()), () -> "rooms " + fi + " and " + fj + " overlap\n" + l.describe());
			}
		}
		Map<Integer, Integer> children = new HashMap<>();
		for (RoomLayout.PlacedRoom r : rooms) {
			if (r.parent() >= 0 && !r.cap()) children.merge(r.parent(), 1, Integer::sum);
			if (!r.cap()) {
				assertTrue(r.depth() <= t.maxDepth(), "depth " + r.depth());
				assertTrue(r.y() >= t.minDy() && r.y() <= t.maxDy(), "vertical range " + r.y());
			}
		}
		for (int c : children.values()) assertTrue(c <= t.maxBranching(), "branching " + c);
		int connectorCount = 0;
		for (RoomLayout.PlacedRoom r : rooms) connectorCount += r.blueprint().connectors().size();
		for (RoomLayout.Link link : l.links()) {
			Connector a = conn(rooms.get(link.a()), link.connectorA());
			Connector b = conn(rooms.get(link.b()), link.connectorB());
			assertTrue(ConnectorMatcher.compatible(a, b), "link " + link);
			assertEquals(a.x() + a.facing().dx(), b.x(), "adjacent x " + link);
			assertEquals(a.y(), b.y(), "same y " + link);
			assertEquals(a.z() + a.facing().dz(), b.z(), "adjacent z " + link);
		}
		assertEquals(connectorCount, 2 * l.links().size() + l.openEnds().size(), () -> "every connector is either joined or reported open\n" + l.describe());
		if (!l.fallback()) {
			assertTrue(l.roomCount() >= t.minRooms() && l.roomCount() <= t.maxRooms(), "room count " + l.roomCount());
			for (Theme.TagRule rule : t.rules()) assertTrue(rule.count().contains(l.countTag(rule.tag())), () -> rule + " in\n" + l.describe());
		}
	}

	@Test
	void sameSeedSameLayout() {
		Theme t = dungeon();
		for (long seed = 0; seed < 20; seed++) {
			assertEquals(RoomGenerator.generate(t, seed, 8).describe(), RoomGenerator.generate(t, seed, 8).describe());
		}
		assertNotEquals(RoomGenerator.generate(t, 1, 8).describe(), RoomGenerator.generate(t, 2, 8).describe());
	}

	@Test
	void rulesAndGeometryHoldForManySeeds() {
		Theme t = dungeon();
		int fallbacks = 0, vertical = 0;
		for (long seed = 0; seed < 300; seed++) {
			RoomLayout l = RoomGenerator.generate(t, seed * 7919L, 8);
			checkInvariants(t, l);
			if (l.fallback()) fallbacks++;
			for (RoomLayout.PlacedRoom r : l.rooms()) if (r.y() != 0) { vertical++; break; }
			assertEquals(1, l.countTag("boss") + (l.fallback() ? 1 - l.countTag("boss") : 0));
		}
		assertTrue(fallbacks < 15, "fallbacks: " + fallbacks);
		assertTrue(vertical > 10, "stairs should produce vertical growth in some layouts: " + vertical);
	}

	@Test
	void deadEndsAreCappedWhenACapFits() {
		Theme t = dungeon();
		int open = 0, caps = 0;
		for (long seed = 0; seed < 100; seed++) {
			RoomLayout l = RoomGenerator.generate(t, seed, 8);
			open += l.openEnds().size();
			caps += l.rooms().size() - l.roomCount();
		}
		assertTrue(caps > 100, "caps placed: " + caps);
		assertTrue(open < caps / 10, "most dead ends are capped; open " + open + " vs caps " + caps);
	}

	@Test
	void loopsCloseWhereConnectorsMeet() {
		Theme t = Theme.builder(id("grid")).start(CROSS).room(CROSS, weight(1)).rooms(20, 30).maxDepth(12).maxBranching(3).allowLoops().build();
		int loops = 0;
		for (long seed = 0; seed < 40; seed++) {
			RoomLayout l = RoomGenerator.generate(t, seed, 4);
			checkInvariants(t, l);
			for (RoomLayout.Link link : l.links()) if (link.loop()) loops++;
		}
		assertTrue(loops > 0, "a grid of crossings must close some loops");
	}

	@Test
	void impossibleLayoutsFallBackWithoutThrowing() {
		Theme tiny = Theme.builder(id("tiny")).start(ENTRY).room(HALL, weight(1), tags("corridor")).room(BOSS, tags("boss"))
				.required(tag("boss"), exactly(1)).rooms(3, 6).maxRadius(8).retryBudget(5).build();
		RoomLayout l = RoomGenerator.generate(tiny, 42, 99);
		assertTrue(l.fallback());
		assertEquals(5, l.attempts(), "the theme's own budget wins");
		assertFalse(l.problems().isEmpty());
		checkInvariants(tiny, l);
		for (RoomLayout.PlacedRoom r : l.rooms()) {
			assertTrue(Math.abs(r.box().minX() - 3) <= 8 && Math.abs(r.box().maxX() - 3) <= 8, "radius respected");
		}
	}

	@Test
	void maxCountsAreNeverExceeded() {
		Theme t = Theme.builder(id("limits")).start(CROSS).room(CROSS, weight(5), tags("junction"), max(4)).room(HALL, weight(1), tags("corridor"))
				.tagCount("junction", atMost(4)).rooms(10, 20).build();
		for (long seed = 0; seed < 100; seed++) {
			RoomLayout l = RoomGenerator.generate(t, seed, 8);
			int crosses = 0;
			for (RoomLayout.PlacedRoom r : l.rooms()) if (!r.cap() && r.index() > 0 && r.blueprint() == CROSS) crosses++;
			assertTrue(crosses <= 4, "room max");
			assertTrue(l.countTag("junction") <= 4, "tag max");
		}
	}

	@Test
	void largeThemesStayFast() {
		Theme t = Theme.builder(id("big")).start(ENTRY).room(HALL, weight(4)).room(CROSS, weight(2)).room(STAIRS, weight(1)).room(BOSS, tags("boss"))
				.required(tag("boss"), exactly(1)).rooms(100, 200).maxDepth(40).maxBranching(3).maxRadius(112).capDeadEnds(CAP).build();
		long t0 = System.nanoTime();
		for (long seed = 0; seed < 20; seed++) checkInvariants(t, RoomGenerator.generate(t, seed, 32));
		long ms = (System.nanoTime() - t0) / 1_000_000;
		assertTrue(ms < 5_000, "20 large layouts took " + ms + " ms");
	}

	@Test
	void validationNamesThemeAndField() {
		ThemeException e = assertThrows(ThemeException.class, () -> Theme.builder(id("t1")).room(HALL).build());
		assertTrue(e.getMessage().contains("Theme test:t1: start:"), e.getMessage());
		e = assertThrows(ThemeException.class, () -> Theme.builder(id("t2")).start(ENTRY).room(HALL).required("boss", exactly(1)).build());
		assertTrue(e.getMessage().contains("required(boss)"), e.getMessage());
		Blueprint wide = Blueprint.builder(id("wide"), 5, 4, 5).fill(0, 0, 0, 4, 0, 4, Role.FLOOR)
				.connector("w", C, 1, 1, 0, Facing.NORTH, 2, 2).build();
		e = assertThrows(ThemeException.class, () -> Theme.builder(id("t3")).start(wide).room(HALL).build());
		assertTrue(e.getMessage().contains("room test:wide: connector 'w'"), e.getMessage());
		e = assertThrows(ThemeException.class, () -> Theme.builder(id("t4")).start(ENTRY).room(HALL).rooms(5, 600).build());
		assertTrue(e.getMessage().contains("maxRooms"), e.getMessage());
		e = assertThrows(ThemeException.class, () -> Theme.builder(id("t5")).start(ENTRY).room(HALL).room(BOSS, tags("boss"), max(1))
				.required("boss", atLeast(2)).build());
		assertTrue(e.getMessage().contains("allow at most 1"), e.getMessage());
		Blueprint noConn = Blueprint.builder(id("noconn"), 3, 3, 3).build();
		e = assertThrows(ThemeException.class, () -> Theme.builder(id("t6")).start(ENTRY).room(noConn).build());
		assertTrue(e.getMessage().contains("has no connectors"), e.getMessage());
	}

	@Test
	void entranceTagSelectsStartRooms() {
		Theme t = Theme.builder(id("tagged")).room(ENTRY, tags("entrance"), max(1)).room(HALL).rooms(3, 6).build();
		assertEquals(1, t.starts().size());
		RoomLayout l = RoomGenerator.generate(t, 5, 4);
		assertEquals(ENTRY, l.rooms().get(0).blueprint());
		assertEquals(Rot.class, l.rooms().get(0).rotation().getClass());
	}
}
