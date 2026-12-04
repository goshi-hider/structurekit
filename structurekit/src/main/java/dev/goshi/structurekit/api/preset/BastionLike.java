package dev.goshi.structurekit.api.preset;

import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.api.processor.Processors;
import dev.goshi.structurekit.api.room.Theme;
import dev.goshi.structurekit.api.structure.HeightRule;
import dev.goshi.structurekit.api.structure.Placement;
import dev.goshi.structurekit.api.structure.SpawnArea;
import dev.goshi.structurekit.api.structure.SpawnGroup;
import dev.goshi.structurekit.api.structure.StructureBuilder;
import net.minecraft.resources.Identifier;

import java.util.Map;

import static dev.goshi.structurekit.api.room.RoomRules.*;

public final class BastionLike {
	private BastionLike() {
	}

	public static final Palette PALETTE = Palettes.NETHER;

	public static Theme theme(Identifier id) {
		return theme(id, PALETTE);
	}

	public static Theme theme(Identifier id, Palette palette) {
		BlockDef gold = BlockDef.of("minecraft:gold_block"), lava = BlockDef.of("minecraft:lava"), magma = BlockDef.of("minecraft:magma_block");
		BlockDef hay = BlockDef.of("minecraft:hay_block");

		Blueprint gatehouse = PresetRooms.room(PresetRooms.id(id, "gatehouse"), palette, 11, 8, 11, Facing.NORTH, Facing.EAST, Facing.WEST)
				.fill(3, 0, 3, 7, 0, 7, Role.ACCENT)
				.pillar(1, 1, 6, 9, Role.PILLAR).pillar(9, 1, 6, 9, Role.PILLAR)
				.lantern(5, 7, 5, true)
				.build();
		Blueprint hub = PresetRooms.room(PresetRooms.id(id, "hub"), palette, 15, 10, 15, Facing.NORTH, Facing.SOUTH, Facing.EAST, Facing.WEST)
				.custom(c -> {
					for (int x = 5; x <= 9; x++) {
						for (int z = 5; z <= 9; z++) {
							boolean rim = x == 5 || x == 9 || z == 5 || z == 9;
							if (rim) c.set(x, 1, z, Role.LOW_WALL);
							else c.set(x, 0, z, lava);
						}
					}
				})
				.pillar(2, 1, 8, 2, Role.PILLAR).pillar(12, 1, 8, 2, Role.PILLAR).pillar(2, 1, 8, 12, Role.PILLAR).pillar(12, 1, 8, 12, Role.PILLAR)
				.lantern(7, 9, 3, true).lantern(7, 9, 11, true)
				.build();
		Blueprint bridge = Blueprint.builder(PresetRooms.id(id, "bridge"), 5, 6, 17).palette(palette)
				.clear(0, 1, 0, 4, 5, 16)
				.fill(0, 0, 0, 4, 0, 16, Role.FLOOR)
				.fill(0, 1, 1, 0, 1, 15, Role.LOW_WALL).fill(4, 1, 1, 4, 1, 15, Role.LOW_WALL)
				.lantern(0, 2, 8, false).lantern(4, 2, 8, false)
				.connector("north", ConnectorType.CORRIDOR, 1, 1, 0, Facing.NORTH, PresetRooms.DOOR, PresetRooms.DOOR)
				.connector("south", ConnectorType.CORRIDOR, 1, 1, 16, Facing.SOUTH, PresetRooms.DOOR, PresetRooms.DOOR)
				.build();
		Blueprint ramp = PresetRooms.stairs(PresetRooms.id(id, "ramp"), palette, 4)
				.build();
		Blueprint stables = PresetRooms.room(PresetRooms.id(id, "stables"), palette, 11, 7, 13, Facing.NORTH, Facing.SOUTH)
				.custom(c -> {
					for (int z = 1; z <= 11; z++) {
						c.set(3, 1, z, Role.FENCE);
						c.set(7, 1, z, Role.FENCE);
					}
					for (int x : new int[]{1, 2, 8, 9}) {
						c.set(x, 1, 4, Role.FENCE);
						c.set(x, 1, 8, Role.FENCE);
						c.set(x, 1, 2, hay);
						c.set(x, 1, 10, hay);
					}
				})
				.mob("minecraft:hoglin", 1, 1, 6, 90f, true)
				.mob("minecraft:hoglin", 9, 1, 6, 270f, true)
				.chest(5, 1, 6, Facing.EAST, LootTables.of("minecraft:chests/bastion_hoglin_stable"))
				.lantern(5, 6, 3, true).lantern(5, 6, 9, true)
				.build();
		Blueprint treasure = PresetRooms.room(PresetRooms.id(id, "treasure"), palette, 11, 8, 11, Facing.NORTH)
				.fill(3, 0, 5, 7, 0, 9, Role.ACCENT)
				.fill(4, 1, 8, 6, 1, 9, gold)
				.chest(5, 2, 8, Facing.NORTH, LootTables.of("minecraft:chests/bastion_other"))
				.lantern(2, 1, 9, false).lantern(8, 1, 9, false)
				.build();
		Blueprint vault = PresetRooms.room(PresetRooms.id(id, "vault"), palette, 17, 12, 17, Facing.NORTH)
				.fill(5, 1, 6, 11, 2, 12, Role.ACCENT)
				.fill(6, 3, 7, 10, 3, 11, gold)
				.chest(7, 4, 9, Facing.NORTH, LootTables.of("minecraft:chests/bastion_treasure"))
				.chest(9, 4, 9, Facing.NORTH, LootTables.of("minecraft:chests/bastion_treasure"))
				.custom(c -> {
					for (int x = 6; x <= 10; x++) c.setWith(x, 1, 5, Role.STAIR, "facing", "south");
					for (int x = 6; x <= 10; x++) c.setWith(x, 2, 6, Role.STAIR, "facing", "south");
					c.set(1, 0, 1, magma); c.set(15, 0, 1, magma); c.set(1, 0, 15, magma); c.set(15, 0, 15, magma);
				})
				.pillar(3, 1, 10, 3, Role.PILLAR).pillar(13, 1, 10, 3, Role.PILLAR)
				.pillar(3, 1, 10, 13, Role.PILLAR).pillar(13, 1, 10, 13, Role.PILLAR)
				.lantern(8, 11, 4, true).lantern(8, 11, 13, true)
				.build();
		Blueprint cap = PresetRooms.cap(PresetRooms.id(id, "cap"), palette, Role.WALL);

		return Theme.builder(id)
				.start(gatehouse)
				.room(bridge, weight(6), tags("bridge"))
				.room(hub, weight(3), tags("hub"))
				.room(ramp, weight(2), tags("ramp"), max(4))
				.room(stables, weight(1), tags("stables"), max(3))
				.room(treasure, weight(1), tags("treasure"), max(3))
				.room(vault, weight(1), tags("vault"))
				.required(tag("vault"), exactly(1))
				.required(tag("hub"), atLeast(2))
				.required(tag("stables"), atLeast(1))
				.required(tag("treasure"), between(1, 3))
				.rooms(16, 40).maxDepth(12).maxBranching(4)
				.verticalRange(-8, 16)
				.maxRadius(96)
				.capDeadEnds(cap)
				.palette(palette)
				.build();
	}

	public static StructureBuilder structure(Identifier id) {
		Theme theme = theme(id);
		PresetRooms.registerBlueprints(theme);
		return StructureKit.structure(id)
				.theme(theme)
				.biomeTags(Identifier.withDefaultNamespace("is_nether"))
				.dimensions(Conditions.THE_NETHER)
				.placement(Placement.randomSpread(40, 14))
				.height(HeightRule.netherFloor())
				.spawns(SpawnGroup.MONSTER, SpawnArea.STRUCTURE, s -> s
						.add("minecraft:piglin", 10, 2, 4).add("minecraft:piglin_brute", 1, 1, 1).add("minecraft:magma_cube", 2, 1, 2))
				.processors(Processors.crack(0.15),
						Processors.weighted("minecraft:blackstone", Map.of("minecraft:blackstone", 12, "minecraft:gilded_blackstone", 1)),
						Processors.lootFiller(LootTables.of("minecraft:chests/bastion_other"), 0.5));
	}
}
