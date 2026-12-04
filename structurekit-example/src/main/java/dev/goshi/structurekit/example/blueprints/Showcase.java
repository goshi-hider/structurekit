package dev.goshi.structurekit.example.blueprints;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockSource;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.blueprint.SlabType;
import net.minecraft.resources.Identifier;

public final class Showcase {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("structurekit_example", "showcase");

	public static final Blueprint BLUEPRINT = Blueprint.builder(ID, 21, 14, 21)
			.palette(Palettes.RUIN)
			.tags("debug")
			.foundation(Role.FOUNDATION, 10).clearAbove(0)
			.floor(0, 0, 0, 20, 20, Role.FLOOR)
			.cylinder(4, 1, 8, 4, 3, Role.WALL, true)
			.arch(3, 1, 7, Facing.Axis.X, 3, 4, Role.ACCENT, true)
			.ladder(4, 1, 7, 6, Facing.NORTH)
			.dome(4, 9, 4, 3, Role.ACCENT, true)
			.stairRun(8, 1, 2, Facing.EAST, 5, Role.STAIR)
			.slab(14, 1, 2, SlabType.BOTTOM, Role.SLAB).slab(15, 1, 2, SlabType.TOP, Role.SLAB).slab(16, 1, 2, SlabType.DOUBLE, Role.SLAB)
			.fence(12, 1, 10, 18, 1, 10).fence(18, 1, 11, 18, 1, 16)
			.lowWall(12, 1, 16, 17, 1, 16)
			.bed(10, 1, 12, Facing.SOUTH, "blue")
			.sign(14, 1, 12, 4, "StructureKit", "showcase")
			.banner(16, 1, 13, 8, "red")
			.torch(14, 1, 13)
			.chest(18, 1, 3, Facing.WEST, LootTables.SIMPLE_DUNGEON)
			.spawner(16, 1, 4, "minecraft:zombie")
			.mob("minecraft:villager", 10, 1, 15, 0f, true)
			.repeat(3, 2, 0, 0, c -> {
				c.setWith(0, 1, 18, Role.PILLAR, "axis", "y");
				c.set(0, 2, 18, BlockSource.chance(0.4, Role.ACCENT, BlockDef.of("minecraft:cobweb")));
			})
			.build();

	private Showcase() {
	}
}
