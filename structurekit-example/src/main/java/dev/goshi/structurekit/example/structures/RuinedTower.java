package dev.goshi.structurekit.example.structures;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockSource;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import net.minecraft.resources.Identifier;

public final class RuinedTower {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("structurekit_example", "ruined_tower");

	private static final int R = 4, C = 4, TOP = 22;

	public static final Blueprint BLUEPRINT = Blueprint.builder(ID, 9, 24, 9)
			.palette(Palettes.RUIN)
			.tags("towers")
			.foundation(Role.FOUNDATION, 10).clearAbove(2)
			.cylinder(C, 0, 0, C, R, Role.FLOOR, false)
			.cylinder(C, 1, TOP, C, R, Role.WALL, true)
			.cylinder(C, 8, 8, C, R - 1, Role.FLOOR, false)
			.cylinder(C, 15, 15, C, R - 1, Role.FLOOR, false)
			.clear(C, 1, 8, C, 2, 8)
			.clear(C, 8, 1, C, 8, 1).clear(C, 15, 1, C, 15, 1)
			.ladder(C, 1, 16, 1, Facing.SOUTH)
			.clear(0, 5, C, 0, 6, C).clear(8, 5, C, 8, 6, C)
			.clear(0, 12, C, 0, 13, C).clear(8, 12, C, 8, 13, C)
			.clear(C, 19, 0, C, 20, 0)
			.wallTorch(C, 3, 7, Facing.NORTH)
			.chest(C + 2, 16, C, Facing.WEST, LootTables.SIMPLE_DUNGEON)
			.barrel(C - 2, 9, C + 2, Facing.UP, LootTables.SIMPLE_DUNGEON)
			.custom(c -> {
				for (int x = 0; x < 9; x++) {
					for (int z = 0; z < 9; z++) {
						int keep = 18 + (int) Math.floorMod(c.hash(x, 0, z, 9), 2L) + (int) Math.floorMod(c.hash(x, 0, z, 7) ^ c.hash(x / 3, 0, z / 3, 8), 3L);
						for (int y = keep; y <= TOP; y++) c.air(x, y, z);
					}
				}
				BlockSource web = BlockDef.of("minecraft:cobweb");
				for (int i = 0; i < 8; i++) {
					int x = c.random().nextInt(C - 2, C + 2), y = c.random().nextInt(2, 14), z = c.random().nextInt(C - 1, C + 2);
					if (y != 8 && x != C) c.set(x, y, z, web);
				}
			})
			.build();

	private RuinedTower() {
	}
}
