package dev.goshi.structurekit.example.attachments;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.Feature;
import dev.goshi.structurekit.api.blueprint.Role;

public final class Brazier {
	public static final Feature FEATURE = (c, x, y, z, facing) -> {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx != 0 || dz != 0) c.setWith(x + dx, y, z + dz, Role.SLAB, "type", "bottom");
			}
		}
		c.set(x, y, z, BlockDef.of("minecraft:soul_campfire", "lit", "true"));
	};

	private Brazier() {
	}
}
