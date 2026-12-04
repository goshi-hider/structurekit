package dev.goshi.structurekit.example.blueprints;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintBuilder;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.nbt.NbtBlueprints;
import dev.goshi.structurekit.api.nbt.NbtOptions;
import net.minecraft.resources.Identifier;

public final class WishingWell {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("structurekit_example", "wishing_well");

	public static final NbtOptions OPTIONS = NbtOptions.DEFAULT
			.role("minecraft:oak_planks", Role.ROOF)
			.role("minecraft:oak_stairs", Role.ROOF_STAIR)
			.role("minecraft:oak_slab", Role.ROOF_SLAB)
			.role("minecraft:oak_fence", Role.FENCE);

	private WishingWell() {
	}

	public static Blueprint load() {
		return finish(NbtBlueprints.builder(ID, OPTIONS));
	}

	public static Blueprint finish(BlueprintBuilder fromFile) {
		return fromFile
				.palette(Palettes.VILLAGE_PLAINS)
				.tags("wells")
				.foundation(Role.FOUNDATION, 4).clearAbove(1)
				.connector("street", ConnectorType.DOOR, 2, 1, 0, Facing.NORTH, 1, 2)
				.build();
	}
}
