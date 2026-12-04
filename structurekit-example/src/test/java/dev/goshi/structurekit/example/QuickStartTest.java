package dev.goshi.structurekit.example;

import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.blueprint.RoofStyle;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.inject.VillagePools;
import dev.goshi.structurekit.api.inject.VillageType;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuickStartTest {
	static final Blueprint BLUEPRINT = Blueprint.builder(Identifier.fromNamespaceAndPath("mymod", "cozy_house"), 9, 10, 9)
			.palette(Palettes.VILLAGE_PLAINS)
			.tags("houses")
			.foundation(Role.FOUNDATION, 6).clearAbove(1)
			.floor(0, 0, 0, 8, 8, Role.FLOOR)
			.clear(1, 1, 1, 7, 3, 7)
			.walls(0, 1, 0, 8, 4, 8, Role.WALL)
			.roof(RoofStyle.GABLED, 0, 5, 0, 8, 8, Role.WALL)
			.door(4, 1, 0, Facing.NORTH)
			.window(2, 2, 8, 3, 3, 8)
			.chest(1, 1, 6, Facing.EAST, LootTables.VILLAGE_HOUSE)
			.bed(6, 1, 5, Facing.SOUTH, "red")
			.lantern(4, 3, 4, true)
			.connector("entrance", ConnectorType.DOOR, 4, 1, 0, Facing.NORTH, 1, 2)
			.build();

	@Test
	void quickStartBlueprintBakesInEveryVillageAndRotation() {
		assertEquals(5, VillagePools.houses(VillageType.ALL).size());
		for (VillageType v : VillageType.ALL) {
			for (Rot r : Rot.values()) {
				BakedBlueprint b = BLUEPRINT.bake(1, v.palette(), r, Mirror.NONE);
				assertTrue(b.writtenCells() > 100, v + " " + r);
			}
		}
	}
}
