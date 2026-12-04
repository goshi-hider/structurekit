package dev.goshi.structurekit.example.blueprints;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import net.minecraft.resources.Identifier;

import java.util.Map;

public final class AsciiShrine {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("structurekit_example", "ascii_shrine");

	private static final Map<Character, Role> LEGEND = Map.of(
			'#', Role.WALL, 'A', Role.ACCENT, 'g', Role.GLASS_PANE, 'L', Role.LIGHT);

	public static final Blueprint BLUEPRINT = Blueprint.builder(ID, 7, 5, 7)
			.palette(Palettes.STONE)
			.tags("shrines")
			.foundation(Role.FOUNDATION, 8).clearAbove(1)
			.layer(0, LEGEND,
					"#######",
					"#######",
					"#######",
					"#######",
					"#######",
					"#######",
					"#######")
			.layer(1, LEGEND,
					"#######",
					"#.....#",
					"#.....#",
					"#..A..#",
					"#.....#",
					"#.....#",
					"###.###")
			.layer(2, LEGEND,
					"#######",
					"g.....g",
					"#.....#",
					"#..L..#",
					"#.....#",
					"g.....g",
					"###.###")
			.layer(3, LEGEND,
					"#######",
					"#.....#",
					"#.....#",
					"#.....#",
					"#.....#",
					"#.....#",
					"#######")
			.layer(4, LEGEND,
					"#######",
					"#######",
					"#######",
					"#######",
					"#######",
					"#######",
					"#######")
			.connector("gate", ConnectorType.DOOR, 3, 1, 6, Facing.SOUTH, 1, 2)
			.build();

	private AsciiShrine() {
	}
}
