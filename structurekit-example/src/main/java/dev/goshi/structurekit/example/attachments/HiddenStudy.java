package dev.goshi.structurekit.example.attachments;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import net.minecraft.resources.Identifier;

public final class HiddenStudy {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("structurekit_example", "hidden_study");

	public static final Blueprint BLUEPRINT = Blueprint.builder(ID, 9, 6, 9)
			.palette(Palettes.STONE)
			.tags("attachments")
			.hollowBox(0, 0, 0, 8, 5, 8, Role.WALL)
			.floor(0, 0, 0, 8, 8, Role.FLOOR)
			.clear(3, 1, 0, 5, 3, 0)
			.connector("door", ConnectorType.CORRIDOR, 3, 1, 0, Facing.NORTH, 3, 3)
			.custom(c -> {
				for (int z = 2; z <= 7; z++) {
					for (int y = 1; y <= 3; y++) {
						c.set(1, y, z, BlockDef.of("minecraft:bookshelf"));
						c.set(7, y, z, BlockDef.of("minecraft:bookshelf"));
					}
				}
			})
			.feature(Brazier.FEATURE, 4, 1, 4, Facing.NORTH)
			.chest(4, 1, 7, Facing.NORTH, LootTables.of("minecraft:chests/stronghold_library"))
			.wallSign(4, 3, 7, Facing.NORTH, "StructureKit", "attachment", "(M8 example)")
			.lantern(4, 4, 2, true)
			.build();

	private HiddenStudy() {
	}
}
