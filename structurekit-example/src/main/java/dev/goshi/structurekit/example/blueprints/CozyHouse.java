package dev.goshi.structurekit.example.blueprints;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.blueprint.RoofStyle;
import net.minecraft.resources.Identifier;

public final class CozyHouse {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("structurekit_example", "cozy_house");

	public static final Blueprint BLUEPRINT = Blueprint.builder(ID, 9, 10, 9)
			.palette(Palettes.VILLAGE_PLAINS)
			.tags("houses", "village")
			.foundation(Role.FOUNDATION, 6).clearAbove(1)
			.floor(0, 0, 0, 8, 8, Role.FLOOR)
			.clear(1, 1, 1, 7, 3, 7)
			.walls(0, 1, 0, 8, 4, 8, Role.WALL)
			.ceiling(4, 0, 0, 8, 8, Role.FLOOR)
			.pillar(0, 1, 4, 0, Role.PILLAR).pillar(8, 1, 4, 0, Role.PILLAR)
			.pillar(0, 1, 4, 8, Role.PILLAR).pillar(8, 1, 4, 8, Role.PILLAR)
			.roof(RoofStyle.GABLED, 0, 5, 0, 8, 8, Role.WALL)
			.door(4, 1, 0, Facing.NORTH)
			.window(2, 2, 8, 3, 3, 8).window(5, 2, 8, 6, 3, 8)
			.window(0, 2, 3, 0, 3, 4).window(8, 2, 3, 8, 3, 4)
			.chest(1, 1, 6, Facing.EAST, LootTables.VILLAGE_HOUSE)
			.bed(6, 1, 5, Facing.SOUTH, "red")
			.lantern(4, 3, 4, true)
			.connector("entrance", ConnectorType.DOOR, 4, 1, 0, Facing.NORTH, 1, 2)
			.build();

	private CozyHouse() {
	}
}
