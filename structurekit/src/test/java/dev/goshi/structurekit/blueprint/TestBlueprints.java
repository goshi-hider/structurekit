package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.*;
import net.minecraft.resources.Identifier;

import java.util.Map;

final class TestBlueprints {
	private TestBlueprints() {}

	static Identifier id(String p) { return Identifier.fromNamespaceAndPath("test", p); }

	static Blueprint house() {
		return Blueprint.builder(id("house"), 23, 14, 17)
				.palette(Palettes.VILLAGE_PLAINS)
				.foundation(Role.FOUNDATION, 6).clearAbove(2)
				.floor(0, 0, 0, 22, 16, Role.FLOOR)
				.hollowBox(1, 1, 1, 15, 5, 11, Role.WALL)
				.pillar(1, 1, 5, 1, Role.PILLAR).pillar(15, 1, 5, 11, Role.PILLAR)
				.roof(RoofStyle.GABLED, 0, 6, 0, 16, 12, Role.WALL)
				.door(8, 1, 1, Facing.NORTH)
				.windowRow(3, 2, 1, Facing.EAST, 3, 1, 2, 2, Role.GLASS_PANE)
				.stairRun(17, 1, 2, Facing.SOUTH, 4, Role.STAIR)
				.fence(18, 1, 8, 22, 1, 8).fence(22, 1, 9, 22, 1, 15)
				.chest(3, 1, 9, Facing.WEST, LootTables.VILLAGE_HOUSE)
				.bed(10, 1, 9, Facing.SOUTH, "red")
				.wallSign(2, 3, 2, Facing.EAST, "Hello", "World")
				.sphere(19, 3, 12, 3, Role.ACCENT, false)
				.mob("minecraft:villager", 5, 1, 5, 90f, true)
				.connector("front", ConnectorType.DOOR, 8, 1, 1, Facing.NORTH, 3, 2)
				.build();
	}

	static Blueprint decorated() {
		return Blueprint.builder(id("decorated"), 12, 6, 12)
				.palette(Palettes.RUIN)
				.fill(0, 0, 0, 11, 0, 11, Role.FLOOR)
				.walls(0, 1, 0, 11, 4, 11, Role.WALL)
				.custom(c -> {
					for (int i = 0; i < 20; i++) {
						int x = c.random().nextInt(1, 10), z = c.random().nextInt(1, 10);
						c.set(x, 1, z, BlockSource.chance(0.5, Role.ACCENT, BlockDef.of("minecraft:cobweb")));
					}
				})
				.build();
	}

	static Map<Character, BlockSource> legend() {
		return Map.of('#', Role.WALL, 'g', Role.GLASS_PANE);
	}
}
