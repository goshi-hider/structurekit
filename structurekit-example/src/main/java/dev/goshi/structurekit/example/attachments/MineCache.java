package dev.goshi.structurekit.example.attachments;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Role;
import net.minecraft.resources.Identifier;

public final class MineCache {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("structurekit_example", "mine_cache");

	public static final Palette PALETTE = Palette.builder(Identifier.fromNamespaceAndPath("structurekit_example", "mine"))
			.put(Role.WALL, "minecraft:oak_planks").put(Role.FLOOR, "minecraft:oak_planks").put(Role.PILLAR, "minecraft:oak_log")
			.put(Role.FENCE, "minecraft:oak_fence").put(Role.LIGHT, "minecraft:lantern").put(Role.SLAB, "minecraft:oak_slab")
			.register();

	public static final Blueprint BLUEPRINT = Blueprint.builder(ID, 7, 5, 7)
			.palette(PALETTE)
			.tags("attachments")
			.fill(0, 0, 0, 6, 0, 6, Role.FLOOR)
			.clear(1, 1, 0, 5, 3, 5)
			.connector("door", ConnectorType.CORRIDOR, 2, 1, 0, Facing.NORTH, 3, 3)
			.pillar(1, 1, 3, 1, Role.PILLAR).pillar(5, 1, 3, 1, Role.PILLAR).pillar(1, 1, 3, 5, Role.PILLAR).pillar(5, 1, 3, 5, Role.PILLAR)
			.fill(0, 4, 0, 6, 4, 6, Role.WALL)
			.set(2, 1, 5, BlockDef.of("minecraft:barrel", "facing", "up")).set(4, 1, 5, BlockDef.of("minecraft:barrel", "facing", "up"))
			.set(3, 1, 5, BlockDef.of("minecraft:chest", "facing", "north"))
			.lantern(3, 3, 3, true)
			.build();

	private MineCache() {
	}
}
