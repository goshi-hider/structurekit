package dev.goshi.structurekit.api.blueprint;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Role implements BlockSource {
	private static final Map<String, Role> ALL = new ConcurrentHashMap<>();

	public static final Role WALL = define("wall", null);
	public static final Role FLOOR = define("floor", WALL);
	public static final Role ROOF = define("roof", WALL);
	public static final Role ACCENT = define("accent", WALL);
	public static final Role PILLAR = define("pillar", WALL);
	public static final Role BEAM = define("beam", PILLAR);
	public static final Role STAIR = define("stair", null);
	public static final Role SLAB = define("slab", null);
	public static final Role ROOF_STAIR = define("roof_stair", STAIR);
	public static final Role ROOF_SLAB = define("roof_slab", SLAB);
	public static final Role GLASS = define("glass", null);
	public static final Role GLASS_PANE = define("glass_pane", GLASS);
	public static final Role DOOR = define("door", null);
	public static final Role TRAPDOOR = define("trapdoor", null);
	public static final Role FENCE = define("fence", null);
	public static final Role FENCE_GATE = define("fence_gate", null);
	public static final Role LOW_WALL = define("low_wall", FENCE);
	public static final Role LIGHT = define("light", null);
	public static final Role FOUNDATION = define("foundation", WALL);
	public static final Role PATH = define("path", FLOOR);
	public static final Role SIGN = define("sign", null);
	public static final Role WALL_SIGN = define("wall_sign", null);

	private final String name;
	private final Role fallback;
	private final int salt;

	private Role(String name, Role fallback) {
		this.name = name;
		this.fallback = fallback;
		this.salt = name.hashCode();
	}

	private static Role define(String name, Role fallback) {
		Role r = new Role(name, fallback);
		if (ALL.putIfAbsent(name, r) != null) throw new BlueprintException("Duplicate role '" + name + "'");
		return r;
	}

	public static Role custom(String name, Role fallback) {
		return define(name, fallback);
	}

	public static Role of(String name) { return ALL.get(name); }

	public String name() { return name; }

	public Role fallback() { return fallback; }

	@Override
	public BlockDef resolve(BuildContext ctx, int x, int y, int z) {
		return ctx.palette().resolve(this, ctx.hash(x, y, z, salt));
	}

	@Override
	public String toString() { return "Role[" + name + "]"; }
}
