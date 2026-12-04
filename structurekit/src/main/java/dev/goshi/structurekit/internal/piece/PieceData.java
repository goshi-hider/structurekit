package dev.goshi.structurekit.internal.piece;

import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintPlacer;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Rot;
import net.minecraft.resources.Identifier;

import java.util.List;

public record PieceData(Identifier blueprintId, int x, int y, int z, Rot rot, Mirror mirror, long seed,
						Identifier paletteId, Box bounds, int sizeX, int sizeY, int sizeZ) {
	public static final int VERSION = 1;

	private static final String K_VERSION = "sk_v", K_ID = "sk_bp", K_X = "sk_x", K_Y = "sk_y", K_Z = "sk_z", K_ROT = "sk_rot",
			K_MIR = "sk_mir", K_SEED = "sk_seed", K_PAL = "sk_pal", K_SX = "sk_sx", K_SY = "sk_sy", K_SZ = "sk_sz";
	private static final String[] K_BB = {"sk_bb0", "sk_bb1", "sk_bb2", "sk_bb3", "sk_bb4", "sk_bb5"};

	public static PieceData create(BakedBlueprint baked, int x, int y, int z) {
		Blueprint bp = baked.blueprint();
		Identifier pal = baked.palette() == bp.defaultPalette() ? null : baked.palette().id();
		return new PieceData(bp.id(), x, y, z, baked.rotation(), baked.mirror(), baked.seed(), pal,
				BlueprintPlacer.affectedBox(baked, x, y, z), baked.sizeX(), baked.sizeY(), baked.sizeZ());
	}

	public void write(DataSink out) {
		out.putInt(K_VERSION, VERSION);
		out.putString(K_ID, blueprintId.toString());
		out.putInt(K_X, x);
		out.putInt(K_Y, y);
		out.putInt(K_Z, z);
		out.putString(K_ROT, rot.name());
		out.putString(K_MIR, mirror.name());
		out.putLong(K_SEED, seed);
		if (paletteId != null) out.putString(K_PAL, paletteId.toString());
		int[] bb = {bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ()};
		for (int i = 0; i < 6; i++) out.putInt(K_BB[i], bb[i]);
		out.putInt(K_SX, sizeX);
		out.putInt(K_SY, sizeY);
		out.putInt(K_SZ, sizeZ);
	}

	public static PieceData read(DataSource in, List<String> warnings) {
		try {
			if (in.has(K_VERSION) && in.getInt(K_VERSION) > VERSION) {
				warnings.add("piece was saved by a newer StructureKit (format " + in.getInt(K_VERSION) + " > " + VERSION + "); reading it best-effort");
			}
			Identifier id = in.has(K_ID) ? parseId(in.getString(K_ID)) : null;
			if (id == null) {
				warnings.add("piece has no valid blueprint id");
				return null;
			}
			int x = i(in, K_X, 0), y = i(in, K_Y, 0), z = i(in, K_Z, 0);
			Rot rot = enumOf(Rot.class, in, K_ROT, Rot.NONE, warnings);
			Mirror mirror = enumOf(Mirror.class, in, K_MIR, Mirror.NONE, warnings);
			long seed = in.has(K_SEED) ? in.getLong(K_SEED) : 0L;
			Identifier pal = null;
			if (in.has(K_PAL)) {
				pal = parseId(in.getString(K_PAL));
				if (pal == null) warnings.add("piece has an invalid palette id '" + in.getString(K_PAL) + "'; using the blueprint default");
			}
			Box bounds;
			if (has6(in)) {
				bounds = new Box(in.getInt(K_BB[0]), in.getInt(K_BB[1]), in.getInt(K_BB[2]), in.getInt(K_BB[3]), in.getInt(K_BB[4]), in.getInt(K_BB[5]));
			} else {
				bounds = new Box(x, y, z, x, y, z);
				warnings.add("piece has no saved bounds; it will not place anything");
			}
			return new PieceData(id, x, y, z, rot, mirror, seed, pal, bounds, i(in, K_SX, 0), i(in, K_SY, 0), i(in, K_SZ, 0));
		} catch (RuntimeException e) {
			warnings.add("piece data is corrupt: " + e);
			return null;
		}
	}

	private static boolean has6(DataSource in) {
		for (String k : K_BB) if (!in.has(k)) return false;
		return true;
	}

	private static int i(DataSource in, String key, int fallback) { return in.has(key) ? in.getInt(key) : fallback; }

	private static <E extends Enum<E>> E enumOf(Class<E> type, DataSource in, String key, E fallback, List<String> warnings) {
		if (!in.has(key)) return fallback;
		String name = in.getString(key);
		for (E e : type.getEnumConstants()) if (e.name().equals(name)) return e;
		warnings.add("unknown " + type.getSimpleName() + " '" + name + "'; using " + fallback);
		return fallback;
	}

	static Identifier parseId(String s) {
		try {
			int c = s.indexOf(':');
			if (s.isEmpty() || c == 0 || c == s.length() - 1) return null;
			return c < 0 ? Identifier.fromNamespaceAndPath("minecraft", s) : Identifier.fromNamespaceAndPath(s.substring(0, c), s.substring(c + 1));
		} catch (RuntimeException e) {
			return null;
		}
	}
}
