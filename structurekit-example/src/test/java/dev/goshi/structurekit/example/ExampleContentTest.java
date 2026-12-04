package dev.goshi.structurekit.example;

import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.room.RoomLayout;
import dev.goshi.structurekit.api.blueprint.Connector;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.example.attachments.DesertCamp;
import dev.goshi.structurekit.example.attachments.HiddenStudy;
import dev.goshi.structurekit.example.attachments.MineCache;
import dev.goshi.structurekit.example.structures.DungeonRooms;
import dev.goshi.structurekit.example.structures.RuinedTower;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExampleContentTest {
	@Test
	void blueprintsBakeInEveryOrientation() {
		Blueprint[] all = {RuinedTower.BLUEPRINT, DungeonRooms.ENTRANCE, DungeonRooms.CORRIDOR, DungeonRooms.JUNCTION,
				DungeonRooms.STAIRWELL, DungeonRooms.TREASURE, DungeonRooms.BOSS, DungeonRooms.CAP,
				HiddenStudy.BLUEPRINT, MineCache.BLUEPRINT, DesertCamp.BLUEPRINT};
		for (Blueprint bp : all) {
			for (Rot r : Rot.values()) {
				BakedBlueprint b = bp.bake(42, bp.defaultPalette(), r, Mirror.NONE);
				assertTrue(b.writtenCells() > 0, bp.id() + " " + r);
			}
		}
	}

	@Test
	void attachmentRoomsHaveOneDoorwayAtFloorPlusOne() {
		for (Blueprint bp : new Blueprint[]{HiddenStudy.BLUEPRINT, MineCache.BLUEPRINT}) {
			Connector c = bp.connectors(Rot.NONE, Mirror.NONE).get(0);
			assertEquals(1, bp.connectors(Rot.NONE, Mirror.NONE).size(), bp.id().toString());
			assertEquals(1, c.y());
			assertEquals(Facing.NORTH, c.facing());
		}
	}

	@Test
	void dungeonLayoutsMeetTheirRules() {
		int fallbacks = 0;
		for (long seed = 0; seed < 200; seed++) {
			RoomLayout l = StructureKit.generateLayout(DungeonRooms.THEME, seed * 1_000_003L);
			if (l.fallback()) {
				fallbacks++;
				continue;
			}
			assertEquals(1, l.countTag("boss"), () -> String.join(" | ", l.describe()));
			assertTrue(l.countTag("treasure") >= 1 && l.countTag("treasure") <= 2);
			assertTrue(l.roomCount() >= 12 && l.roomCount() <= 30);
		}
		assertTrue(fallbacks <= 4, "fallbacks: " + fallbacks);
	}
}
