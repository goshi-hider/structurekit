package dev.goshi.structurekit.example.attachments;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import net.minecraft.resources.Identifier;

public final class DesertCamp {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("structurekit_example", "desert_camp");

	public static final Blueprint BLUEPRINT = Blueprint.builder(ID, 7, 5, 7)
			.palette(Palettes.VILLAGE_DESERT)
			.tags("attachments")
			.foundation(Role.FOUNDATION, 4).clearAbove(1)
			.pillar(0, 0, 3, 0, Role.FENCE).pillar(4, 0, 3, 0, Role.FENCE).pillar(0, 0, 3, 4, Role.FENCE).pillar(4, 0, 3, 4, Role.FENCE)
			.fill(0, 4, 0, 4, 4, 4, BlockDef.of("minecraft:white_wool"))
			.set(2, 0, 3, BlockDef.of("minecraft:barrel", "facing", "up"))
			.chest(1, 0, 3, Facing.SOUTH, LootTables.of("minecraft:chests/desert_pyramid"))
			.set(5, 0, 5, BlockDef.of("minecraft:campfire", "lit", "true"))
			.bed(2, 0, 1, Facing.EAST, "orange")
			.build();

	private DesertCamp() {
	}
}
