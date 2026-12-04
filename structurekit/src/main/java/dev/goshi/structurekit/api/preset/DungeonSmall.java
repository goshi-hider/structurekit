package dev.goshi.structurekit.api.preset;

import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.blueprint.BlockDef;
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

public final class DungeonSmall {
	private DungeonSmall() {
	}

	public static final Palette PALETTE = Palettes.RUIN;

	public static Theme theme(Identifier id) {
		return theme(id, PALETTE);
	}

	public static Theme theme(Identifier id, Palette palette) {
		Blueprint entrance = PresetRooms.room(PresetRooms.id(id, "entrance"), palette, 9, 6, 9, Facing.NORTH, Facing.EAST, Facing.WEST)
				.pillar(1, 1, 4, 1, Role.PILLAR).pillar(7, 1, 4, 1, Role.PILLAR).pillar(1, 1, 4, 7, Role.PILLAR).pillar(7, 1, 4, 7, Role.PILLAR)
				.lantern(4, 4, 4, true)
				.build();
		Blueprint corridor = PresetRooms.corridor(PresetRooms.id(id, "corridor"), palette, 11)
				.wallTorch(1, 2, 5, Facing.EAST)
				.set(3, 3, 2, BlockDef.of("minecraft:cobweb"))
				.build();
		Blueprint junction = PresetRooms.room(PresetRooms.id(id, "junction"), palette, 9, 5, 9, Facing.NORTH, Facing.SOUTH, Facing.EAST, Facing.WEST)
				.pillar(4, 1, 3, 4, Role.PILLAR)
				.lantern(4, 3, 3, true)
				.build();
		Blueprint corner = PresetRooms.room(PresetRooms.id(id, "corner"), palette, 7, 5, 7, Facing.NORTH, Facing.EAST)
				.barrel(1, 1, 5, Facing.UP, LootTables.SIMPLE_DUNGEON)
				.set(5, 3, 5, BlockDef.of("minecraft:cobweb"))
				.build();
		Blueprint cells = PresetRooms.room(PresetRooms.id(id, "cells"), palette, 11, 5, 9, Facing.NORTH, Facing.SOUTH)
				.custom(c -> {
					for (int z = 1; z <= 7; z++) {
						for (int y = 1; y <= 3; y++) {
							c.set(3, y, z, Role.GLASS_PANE);
							c.set(7, y, z, Role.GLASS_PANE);
						}
					}
					for (int y = 1; y <= 3; y++) {
						c.set(1, y, 4, Role.WALL); c.set(2, y, 4, Role.WALL);
						c.set(8, y, 4, Role.WALL); c.set(9, y, 4, Role.WALL);
					}
				})
				.set(1, 1, 1, BlockDef.of("minecraft:barrel", "facing", "up"))
				.wallTorch(5, 3, 7, Facing.NORTH)
				.build();
		Blueprint treasure = PresetRooms.room(PresetRooms.id(id, "treasure"), palette, 7, 5, 7, Facing.NORTH)
				.fill(2, 0, 3, 4, 0, 5, Role.ACCENT)
				.chest(3, 1, 5, Facing.NORTH, LootTables.SIMPLE_DUNGEON)
				.lantern(1, 1, 5, false).lantern(5, 1, 5, false)
				.build();
		Blueprint boss = PresetRooms.room(PresetRooms.id(id, "boss"), palette, 13, 8, 13, Facing.NORTH)
				.pillar(3, 1, 6, 3, Role.PILLAR).pillar(9, 1, 6, 3, Role.PILLAR)
				.pillar(3, 1, 6, 9, Role.PILLAR).pillar(9, 1, 6, 9, Role.PILLAR)
				.fill(4, 0, 4, 8, 0, 8, Role.ACCENT)
				.spawner(6, 1, 6, "minecraft:zombie")
				.chest(6, 1, 11, Facing.NORTH, LootTables.SIMPLE_DUNGEON)
				.lantern(3, 7, 6, true).lantern(9, 7, 6, true)
				.build();
		Blueprint cap = PresetRooms.cap(PresetRooms.id(id, "cap"), palette, Role.WALL);

		return Theme.builder(id)
				.start(entrance)
				.room(corridor, weight(6), tags("corridor"))
				.room(junction, weight(3), tags("junction"))
				.room(corner, weight(3), tags("corridor"))
				.room(cells, weight(2), tags("cells"), max(2))
				.room(treasure, weight(1), tags("treasure"), max(2))
				.room(boss, weight(1), tags("boss"))
				.required(tag("boss"), exactly(1))
				.required(tag("treasure"), between(1, 2))
				.rooms(8, 16).maxDepth(8).maxBranching(3)
				.maxRadius(48)
				.capDeadEnds(cap)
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
				.placement(Placement.randomSpread(32, 10))
				.step(GenStep.UNDERGROUND_STRUCTURES)
				.height(HeightRule.fixedY(-30, 10))
				.spawns(SpawnGroup.MONSTER, SpawnArea.PIECE, s -> s.add("minecraft:zombie", 10, 1, 3).add("minecraft:skeleton", 6, 1, 2))
				.processors(Processors.crack(0.15), Processors.lootFiller(LootTables.SIMPLE_DUNGEON, 0.5));
	}
}
