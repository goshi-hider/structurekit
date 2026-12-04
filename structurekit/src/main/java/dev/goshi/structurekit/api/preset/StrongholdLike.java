package dev.goshi.structurekit.api.preset;

import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockSource;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.api.processor.Processors;
import dev.goshi.structurekit.api.room.Theme;
import dev.goshi.structurekit.api.structure.GenStep;
import dev.goshi.structurekit.api.structure.HeightRule;
import dev.goshi.structurekit.api.structure.Placement;
import dev.goshi.structurekit.api.structure.SpawnArea;
import dev.goshi.structurekit.api.structure.SpawnGroup;
import dev.goshi.structurekit.api.structure.StructureBuilder;
import net.minecraft.resources.Identifier;

import static dev.goshi.structurekit.api.room.RoomRules.*;

public final class StrongholdLike {
	private StrongholdLike() {
	}

	public static final Palette PALETTE = Palettes.STONE;

	public static Theme theme(Identifier id) {
		return theme(id, PALETTE);
	}

	public static Theme theme(Identifier id, Palette palette) {
		Blueprint crossroads = PresetRooms.room(PresetRooms.id(id, "crossroads"), palette, 11, 7, 11, Facing.NORTH, Facing.SOUTH, Facing.EAST, Facing.WEST)
				.pillar(5, 1, 5, 5, Role.PILLAR)
				.lantern(4, 1, 5, false).lantern(6, 1, 5, false)
				.pillar(1, 1, 5, 1, Role.PILLAR).pillar(9, 1, 5, 1, Role.PILLAR).pillar(1, 1, 5, 9, Role.PILLAR).pillar(9, 1, 5, 9, Role.PILLAR)
				.build();
		Blueprint shortHall = PresetRooms.corridor(PresetRooms.id(id, "corridor_short"), palette, 7)
				.wallTorch(1, 2, 3, Facing.EAST)
				.build();
		Blueprint longHall = PresetRooms.corridor(PresetRooms.id(id, "corridor_long"), palette, 13)
				.wallTorch(1, 2, 3, Facing.EAST).wallTorch(3, 2, 9, Facing.WEST)
				.chest(1, 1, 6, Facing.EAST, LootTables.of("minecraft:chests/stronghold_corridor"))
				.build();
		Blueprint turn = PresetRooms.room(PresetRooms.id(id, "turn"), palette, 7, 5, 7, Facing.NORTH, Facing.EAST)
				.pillar(1, 1, 3, 5, Role.PILLAR)
				.build();
		Blueprint tee = PresetRooms.room(PresetRooms.id(id, "tee"), palette, 9, 5, 9, Facing.NORTH, Facing.EAST, Facing.WEST)
				.lantern(4, 3, 4, true)
				.build();
		Blueprint stairs = PresetRooms.stairs(PresetRooms.id(id, "stairs"), palette, 4)
				.wallTorch(1, 6, 9, Facing.EAST)
				.build();
		BlockDef shelf = BlockDef.of("minecraft:bookshelf");
		Blueprint library = PresetRooms.room(PresetRooms.id(id, "library"), palette, 15, 10, 15, Facing.NORTH, Facing.SOUTH)
				.custom(c -> {
					for (int z = 1; z <= 13; z++) {
						for (int y = 1; y <= 7; y++) {
							c.set(1, y, z, shelf);
							c.set(13, y, z, shelf);
						}
					}
					for (int x : new int[]{4, 10}) {
						for (int z = 3; z <= 11; z++) {
							if (z == 7) continue;
							for (int y = 1; y <= 3; y++) c.set(x, y, z, shelf);
						}
					}
					for (int x = 2; x <= 3; x++) for (int z = 1; z <= 13; z++) c.set(x, 5, z, Role.FLOOR);
					for (int x = 11; x <= 12; x++) for (int z = 1; z <= 13; z++) c.set(x, 5, z, Role.FLOOR);
				})
				.ladder(2, 1, 5, 13, Facing.NORTH)
				.set(7, 1, 7, BlockDef.of("minecraft:lectern", "facing", "south"))
				.chest(7, 1, 12, Facing.NORTH, LootTables.of("minecraft:chests/stronghold_library"))
				.lantern(7, 9, 4, true).lantern(7, 9, 10, true)
				.build();
		Blueprint storeroom = PresetRooms.room(PresetRooms.id(id, "storeroom"), palette, 9, 5, 9, Facing.NORTH)
				.set(1, 1, 7, BlockDef.of("minecraft:barrel", "facing", "up")).set(2, 1, 7, BlockDef.of("minecraft:barrel", "facing", "up"))
				.set(7, 1, 7, BlockDef.of("minecraft:barrel", "facing", "up"))
				.chest(4, 1, 7, Facing.NORTH, LootTables.of("minecraft:chests/stronghold_crossing"))
				.wallTorch(4, 3, 7, Facing.NORTH)
				.build();
		BlockDef obsidian = BlockDef.of("minecraft:obsidian"), crying = BlockDef.of("minecraft:crying_obsidian");
		Blueprint gate = PresetRooms.room(PresetRooms.id(id, "gate"), palette, 13, 9, 15, Facing.NORTH)
				.fill(3, 1, 7, 9, 1, 13, Role.ACCENT)
				.custom(c -> {
					for (int x = 3; x <= 9; x++) c.setWith(x, 1, 6, Role.STAIR, "facing", "south");
					for (int x = 4; x <= 8; x++) {
						for (int y = 2; y <= 7; y++) {
							boolean frame = x == 4 || x == 8 || y == 2 || y == 7;
							c.set(x, y, 12, frame ? obsidian : crying);
						}
					}
				})
				.spawner(6, 2, 9, "minecraft:silverfish")
				.window(0, 3, 4, 0, 4, 4).window(12, 3, 4, 12, 4, 4)
				.lantern(2, 8, 7, true).lantern(10, 8, 7, true)
				.build();
		Blueprint rubble = PresetRooms.cap(PresetRooms.id(id, "rubble"), palette,
				BlockSource.randomOf(Role.WALL, Role.WALL, BlockDef.of("minecraft:cobblestone"), BlockDef.of("minecraft:gravel")));

		return Theme.builder(id)
				.start(crossroads)
				.room(shortHall, weight(5), tags("corridor"))
				.room(longHall, weight(4), tags("corridor"))
				.room(turn, weight(4), tags("corridor"))
				.room(tee, weight(3), tags("junction"))
				.room(crossroads, weight(1), tags("junction"))
				.room(stairs, weight(2), tags("stairs"))
				.room(library, weight(1), tags("library"), max(2))
				.room(storeroom, weight(1), tags("storeroom"), max(3))
				.room(gate, weight(1), tags("gate"))
				.required(tag("gate"), exactly(1))
				.required(tag("library"), between(1, 2))
				.rooms(20, 48).maxDepth(16).maxBranching(3)
				.verticalRange(-12, 12)
				.maxRadius(96)
				.allowLoops()
				.capDeadEnds(rubble)
				.palette(palette)
				.build();
	}

	public static StructureBuilder structure(Identifier id) {
		Theme theme = theme(id);
		PresetRooms.registerBlueprints(theme);
		return StructureKit.structure(id)
				.theme(theme)
				.biomeTags(Identifier.withDefaultNamespace("is_overworld"))
				.dimensions(Conditions.OVERWORLD)
				.placement(Placement.randomSpread(64, 24))
				.step(GenStep.UNDERGROUND_STRUCTURES)
				.height(HeightRule.fixedY(-40, -5))
				.spawns(SpawnGroup.MONSTER, SpawnArea.PIECE, s -> s
						.add("minecraft:silverfish", 6, 1, 3).add("minecraft:zombie", 8, 1, 2).add("minecraft:skeleton", 6, 1, 2))
				.processors(Processors.mossify(0.2), Processors.crack(0.12),
						Processors.lootFiller(LootTables.of("minecraft:chests/stronghold_corridor"), 0.6));
	}
}
