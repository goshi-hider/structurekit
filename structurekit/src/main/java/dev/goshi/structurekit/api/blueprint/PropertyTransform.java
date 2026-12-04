package dev.goshi.structurekit.api.blueprint;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

final class PropertyTransform {
	private record Key(BlockDef def, Rot rot, Mirror mirror) {}

	private static final Map<Key, BlockDef> CACHE = new ConcurrentHashMap<>();
	private static final Set<String> RAIL_SHAPES = Set.of("north_south", "east_west", "south_east", "south_west", "north_west", "north_east");

	private PropertyTransform() {
	}

	static BlockDef apply(BlockDef d, Rot rot, Mirror mirror) {
		if ((rot == Rot.NONE && mirror == Mirror.NONE) || d.properties().isEmpty()) return d;
		Key key = new Key(d, rot, mirror);
		BlockDef cached = CACHE.get(key);
		if (cached != null) return cached;
		BlockDef result = compute(d, rot, mirror);
		if (CACHE.size() > 20_000) CACHE.clear();
		CACHE.put(key, result);
		return result;
	}

	private static Facing dir(Facing f, Rot r, Mirror m) { return f.mirror(m).rotate(r); }

	private static BlockDef compute(BlockDef d, Rot r, Mirror m) {
		TreeMap<String, String> p = new TreeMap<>(d.properties());
		String path = d.path();

		String facing = p.get("facing");
		if (facing != null) {
			Facing f = Facing.parse(facing);
			if (f != null) p.put("facing", dir(f, r, m).getName());
		}

		String axis = p.get("axis");
		if (axis != null && r.swapsAxes()) {
			if (axis.equals("x")) p.put("axis", "z");
			else if (axis.equals("z")) p.put("axis", "x");
		}

		String rotation = p.get("rotation");
		if (rotation != null) {
			try {
				p.put("rotation", Integer.toString(rotation16(Integer.parseInt(rotation), r, m)));
			} catch (NumberFormatException ignored) {
			}
		}

		EnumMap<Facing, String> sides = new EnumMap<>(Facing.class);
		for (Facing h : Facing.HORIZONTALS) {
			String v = p.remove(h.getName());
			if (v != null) sides.put(h, v);
		}
		for (Map.Entry<Facing, String> e : sides.entrySet()) p.put(dir(e.getKey(), r, m).getName(), e.getValue());

		if (m != Mirror.NONE) {
			String hinge = p.get("hinge");
			if (hinge != null) p.put("hinge", swapLeftRight(hinge));
			String type = p.get("type");
			if (type != null && path.endsWith("chest") && (type.equals("left") || type.equals("right"))) p.put("type", swapLeftRight(type));
		}

		String shape = p.get("shape");
		if (shape != null) {
			if (path.endsWith("stairs")) {
				if (m != Mirror.NONE) p.put("shape", swapLeftRight(shape));
			} else if (path.contains("rail")) {
				p.put("shape", railShape(shape, r, m));
			}
		}

		String orientation = p.get("orientation");
		if (orientation != null) {
			String[] parts = orientation.split("_");
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < parts.length; i++) {
				Facing f = Facing.parse(parts[i]);
				if (i > 0) sb.append('_');
				sb.append(f == null ? parts[i] : dir(f, r, m).getName());
			}
			p.put("orientation", sb.toString());
		}

		BlockDef out = BlockDef.of(d.id());
		for (Map.Entry<String, String> e : p.entrySet()) out = out.with(e.getKey(), e.getValue());
		return out;
	}

	static int rotation16(int v, Rot r, Mirror m) {
		if (m == Mirror.LEFT_RIGHT) v = (8 - v + 16) % 16;
		else if (m == Mirror.FRONT_BACK) v = (16 - v) % 16;
		return (v + r.quarterTurns() * 4) % 16;
	}

	private static String swapLeftRight(String v) {
		return v.contains("left") ? v.replace("left", "right") : v.contains("right") ? v.replace("right", "left") : v;
	}

	private static String railShape(String s, Rot r, Mirror m) {
		if (s.startsWith("ascending_")) {
			Facing f = Facing.parse(s.substring("ascending_".length()));
			return f == null ? s : "ascending_" + dir(f, r, m).getName();
		}
		String[] parts = s.split("_");
		if (parts.length != 2) return s;
		Facing a = Facing.parse(parts[0]), b = Facing.parse(parts[1]);
		if (a == null || b == null) return s;
		String x = dir(a, r, m).getName(), y = dir(b, r, m).getName();
		String n1 = x + "_" + y;
		return RAIL_SHAPES.contains(n1) ? n1 : y + "_" + x;
	}
}
