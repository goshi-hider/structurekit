package dev.goshi.structurekit.example.structures;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintBuilder;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.room.Theme;
import net.minecraft.resources.Identifier;

import static dev.goshi.structurekit.api.room.RoomRules.*;

public final class DungeonRooms {
	private static final ConnectorType C = ConnectorType.CORRIDOR;

	public static final Blueprint ENTRANCE = room("dungeon_entrance", 9, 6, 9)
			.custom(c -> doorway(c, 3, 0, Facing.NORTH)).connector("n", C, 3, 1, 0, Facing.NORTH, 3, 3)
			.custom(c -> doorway(c, 8, 3, Facing.EAST)).connector("e", C, 8, 1, 3, Facing.EAST, 3, 3)
			.custom(c -> doorway(c, 0, 3, Facing.WEST)).connector("w", C, 0, 1, 3, Facing.WEST, 3, 3)
			.pillar(1, 1, 4, 7, Role.PILLAR).pillar(7, 1, 4, 7, Role.PILLAR)
			.lantern(4, 4, 4, true)
			.wallSign(4, 2, 7, Facing.NORTH, "StructureKit", "dungeon", "(M6 example)")
			.build();

	public static final Blueprint CORRIDOR = room("dungeon_corridor", 5, 5, 11)
			.custom(c -> doorway(c, 1, 0, Facing.NORTH)).connector("a", C, 1, 1, 0, Facing.NORTH, 3, 3)
			.custom(c -> doorway(c, 1, 10, Facing.SOUTH)).connector("b", C, 1, 1, 10, Facing.SOUTH, 3, 3)
			.wallTorch(1, 2, 5, Facing.EAST)
			.build();

	public static final Blueprint JUNCTION = room("dungeon_junction", 9, 5, 9)
			.custom(c -> doorway(c, 3, 0, Facing.NORTH)).connector("n", C, 3, 1, 0, Facing.NORTH, 3, 3)
			.custom(c -> doorway(c, 3, 8, Facing.SOUTH)).connector("s", C, 3, 1, 8, Facing.SOUTH, 3, 3)
			.custom(c -> doorway(c, 8, 3, Facing.EAST)).connector("e", C, 8, 1, 3, Facing.EAST, 3, 3)
			.custom(c -> doorway(c, 0, 3, Facing.WEST)).connector("w", C, 0, 1, 3, Facing.WEST, 3, 3)
			.pillar(4, 1, 3, 4, Role.PILLAR).lantern(4, 1, 3, false)
			.build();

	public static final Blueprint STAIRWELL = room("dungeon_stairwell", 5, 9, 11)
			.custom(c -> doorway(c, 1, 0, Facing.NORTH)).connector("low", C, 1, 1, 0, Facing.NORTH, 3, 3)
			.custom(c -> {
				for (int i = 0; i < 4; i++) {
					for (int x = 1; x <= 3; x++) {
						for (int y = 1; y <= i; y++) c.set(x, y, 3 + i, Role.FLOOR);
						c.setWith(x, i + 1, 3 + i, Role.STAIR, "facing", "south");
					}
				}
				for (int x = 1; x <= 3; x++) for (int y = 1; y <= 4; y++) for (int z = 7; z <= 9; z++) c.set(x, y, z, Role.FLOOR);
				for (int x = 1; x <= 3; x++) for (int y = 5; y <= 7; y++) c.air(x, y, 10);
			})
			.connector("high", C, 1, 5, 10, Facing.SOUTH, 3, 3)
			.wallTorch(1, 6, 8, Facing.EAST)
			.build();

	public static final Blueprint TREASURE = room("dungeon_treasure", 7, 5, 7)
			.custom(c -> doorway(c, 2, 0, Facing.NORTH)).connector("n", C, 2, 1, 0, Facing.NORTH, 3, 3)
			.chest(3, 1, 5, Facing.NORTH, LootTables.SIMPLE_DUNGEON)
			.barrel(1, 1, 5, Facing.UP, LootTables.of("minecraft:chests/abandoned_mineshaft"))
			.lantern(5, 1, 5, false)
			.build();

	public static final Blueprint BOSS = room("dungeon_boss", 13, 8, 13)
			.custom(c -> doorway(c, 5, 0, Facing.NORTH)).connector("n", C, 5, 1, 0, Facing.NORTH, 3, 3)
			.pillar(3, 1, 6, 3, Role.PILLAR).pillar(9, 1, 6, 3, Role.PILLAR)
			.pillar(3, 1, 6, 9, Role.PILLAR).pillar(9, 1, 6, 9, Role.PILLAR)
			.fill(4, 0, 4, 8, 0, 8, Role.ACCENT)
			.spawner(6, 1, 6, "minecraft:zombie")
			.chest(6, 1, 11, Facing.NORTH, LootTables.SIMPLE_DUNGEON)
			.lantern(3, 6, 6, true).lantern(9, 6, 6, true)
			.build();

	public static final Blueprint CAP = Blueprint.builder(id("dungeon_cap"), 5, 5, 1)
			.palette(Palettes.RUIN)
			.fill(0, 0, 0, 4, 4, 0, Role.WALL)
			.set(2, 2, 0, BlockDef.of("minecraft:mossy_cobblestone"))
			.connector("n", C, 1, 1, 0, Facing.NORTH, 3, 3)
			.build();

	public static final Blueprint[] ALL = {ENTRANCE, CORRIDOR, JUNCTION, STAIRWELL, TREASURE, BOSS, CAP};

	public static final Theme THEME = Theme.builder(id("dungeon"))
			.start(ENTRANCE)
			.room(CORRIDOR, weight(6), tags("corridor"))
			.room(JUNCTION, weight(3), tags("junction"))
			.room(STAIRWELL, weight(1), tags("stairs"), max(3))
			.room(TREASURE, weight(1), tags("treasure"), max(2))
			.room(BOSS, weight(1), tags("boss"))
			.required(tag("boss"), exactly(1))
			.required(tag("treasure"), between(1, 2))
			.rooms(12, 30).maxDepth(12).maxBranching(3)
			.verticalRange(-4, 12)
			.maxRadius(64)
			.allowLoops()
			.capDeadEnds(CAP)
			.palette(Palettes.RUIN)
			.build();

	private DungeonRooms() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("structurekit_example", path);
	}

	private static BlueprintBuilder room(String name, int sx, int sy, int sz) {
		return Blueprint.builder(id(name), sx, sy, sz)
				.palette(Palettes.RUIN)
				.tags("dungeon")
				.hollowBox(0, 0, 0, sx - 1, sy - 1, sz - 1, Role.WALL)
				.floor(0, 0, 0, sx - 1, sz - 1, Role.FLOOR);
	}

	private static void doorway(dev.goshi.structurekit.api.blueprint.BuildContext c, int x, int z, Facing facing) {
		for (int w = 0; w < 3; w++) {
			for (int y = 1; y <= 3; y++) {
				if (facing == Facing.NORTH || facing == Facing.SOUTH) c.air(x + w, y, z);
				else c.air(x, y, z + w);
			}
		}
	}
}
