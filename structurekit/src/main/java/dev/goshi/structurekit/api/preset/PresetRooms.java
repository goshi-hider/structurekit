package dev.goshi.structurekit.api.preset;

import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintBuilder;
import dev.goshi.structurekit.api.blueprint.BlockSource;
import dev.goshi.structurekit.api.blueprint.BuildContext;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.room.Room;
import dev.goshi.structurekit.api.room.Theme;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class PresetRooms {
	private PresetRooms() {
	}

	public static final int DOOR = 3;

	public static Identifier id(Identifier base, String name) {
		return Identifier.fromNamespaceAndPath(base.getNamespace(), base.getPath() + "/" + name);
	}

	public static BlueprintBuilder room(Identifier id, Palette palette, int sx, int sy, int sz, Facing... doors) {
		BlueprintBuilder b = Blueprint.builder(id, sx, sy, sz).palette(palette)
				.hollowBox(0, 0, 0, sx - 1, sy - 1, sz - 1, Role.WALL)
				.floor(0, 0, 0, sx - 1, sz - 1, Role.FLOOR);
		for (Facing f : doors) doorway(b, sx, sz, f);
		return b;
	}

	public static BlueprintBuilder doorway(BlueprintBuilder b, int sx, int sz, Facing f) {
		int[] a = anchor(sx, sz, f);
		b.custom(c -> carve(c, a[0], 1, a[1], f));
		return b.connector(name(f), ConnectorType.CORRIDOR, a[0], 1, a[1], f, DOOR, DOOR);
	}

	public static BlueprintBuilder corridor(Identifier id, Palette palette, int length) {
		return room(id, palette, 5, 5, length, Facing.NORTH, Facing.SOUTH);
	}

	public static BlueprintBuilder stairs(Identifier id, Palette palette, int rise) {
		int sy = rise + 5, sz = rise + 7;
		BlueprintBuilder b = Blueprint.builder(id, 5, sy, sz).palette(palette)
				.hollowBox(0, 0, 0, 4, sy - 1, sz - 1, Role.WALL)
				.floor(0, 0, 0, 4, sz - 1, Role.FLOOR)
				.custom(c -> {
					carve(c, 1, 1, 0, Facing.NORTH);
					for (int i = 0; i < rise; i++) {
						for (int x = 1; x <= 3; x++) {
							for (int y = 1; y <= i; y++) c.set(x, y, 3 + i, Role.FLOOR);
							c.setWith(x, i + 1, 3 + i, Role.STAIR, "facing", "south");
						}
					}
					for (int z = 3 + rise; z < sz - 1; z++) for (int x = 1; x <= 3; x++) for (int y = 1; y <= rise; y++) c.set(x, y, z, Role.FLOOR);
					carve(c, 1, rise + 1, sz - 1, Facing.SOUTH);
				});
		return b.connector("low", ConnectorType.CORRIDOR, 1, 1, 0, Facing.NORTH, DOOR, DOOR)
				.connector("high", ConnectorType.CORRIDOR, 1, rise + 1, sz - 1, Facing.SOUTH, DOOR, DOOR);
	}

	public static Blueprint cap(Identifier id, Palette palette, BlockSource fill) {
		return Blueprint.builder(id, 5, 5, 1).palette(palette)
				.fill(0, 0, 0, 4, 4, 0, fill)
				.connector("north", ConnectorType.CORRIDOR, 1, 1, 0, Facing.NORTH, DOOR, DOOR)
				.build();
	}

	public static List<Blueprint> registerBlueprints(Theme theme) {
		List<Blueprint> all = new ArrayList<>();
		for (Room r : theme.starts()) all.add(r.blueprint());
		for (Room r : theme.rooms()) all.add(r.blueprint());
		all.addAll(theme.caps());
		List<Blueprint> out = new ArrayList<>();
		for (Blueprint bp : all) {
			if (out.contains(bp)) continue;
			out.add(bp);
			if (StructureKit.blueprint(bp.id()).orElse(null) != bp) StructureKit.registerBlueprint(bp);
		}
		return out;
	}

	private static int[] anchor(int sx, int sz, Facing f) {
		return switch (f) {
			case NORTH -> new int[]{sx / 2 - 1, 0};
			case SOUTH -> new int[]{sx / 2 - 1, sz - 1};
			case EAST -> new int[]{sx - 1, sz / 2 - 1};
			case WEST -> new int[]{0, sz / 2 - 1};
			default -> throw new IllegalArgumentException("doorways must face a horizontal direction, got " + f);
		};
	}

	private static String name(Facing f) {
		return f.name().toLowerCase(java.util.Locale.ROOT);
	}

	private static void carve(BuildContext c, int x, int y, int z, Facing f) {
		for (int w = 0; w < DOOR; w++) {
			for (int h = 0; h < DOOR; h++) {
				if (f == Facing.NORTH || f == Facing.SOUTH) c.air(x + w, y + h, z);
				else c.air(x, y + h, z + w);
			}
		}
	}
}
