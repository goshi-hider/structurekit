package dev.goshi.structurekit.testmod;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import net.minecraft.resources.Identifier;

public final class MarketStall {
	public static final Identifier ID = Identifier.fromNamespaceAndPath(StructureKitTestMod.MOD_ID, "market_stall");

	public static final Blueprint BLUEPRINT = Blueprint.builder(ID, 7, 6, 7)
			.palette(Palettes.VILLAGE_PLAINS)
			.tags("houses", "village")
			.foundation(Role.FOUNDATION, 5).clearAbove(1)
			.floor(0, 0, 0, 6, 6, Role.FLOOR)
			.clear(0, 1, 0, 6, 4, 6)
			.pillar(0, 1, 4, 0, Role.FENCE).pillar(6, 1, 4, 0, Role.FENCE).pillar(0, 1, 4, 6, Role.FENCE).pillar(6, 1, 4, 6, Role.FENCE)
			.fill(0, 5, 0, 6, 5, 6, BlockDef.of("minecraft:red_wool"))
			.fill(1, 1, 5, 5, 1, 5, BlockDef.of("minecraft:barrel", "facing", "up"))
			.set(3, 2, 5, BlockDef.of("minecraft:melon")).set(2, 2, 5, BlockDef.of("minecraft:pumpkin")).set(4, 2, 5, BlockDef.of("minecraft:hay_block"))
			.lantern(3, 4, 3, true)
			.connector("entrance", ConnectorType.DOOR, 3, 1, 0, Facing.NORTH, 1, 2)
			.build();

	private MarketStall() {
	}
}
