package dev.goshi.structurekit.api.inject;

import net.minecraft.resources.Identifier;

public final class Pools {
	public static final Identifier BUILDING_ENTRANCE = mc("building_entrance");
	public static final Identifier FEATURE = mc("feature");
	public static final Identifier BOTTOM = mc("bottom");

	private Pools() {
	}

	public static PoolTarget of(Identifier pool, Identifier jigsawName) {
		return new PoolTarget(pool, jigsawName, PoolTarget.DefaultAttach.FIRST_CONNECTOR, null, null);
	}

	public static PoolTarget of(String pool, String jigsawName) {
		return of(Identifier.parse(pool), Identifier.parse(jigsawName));
	}

	static Identifier mc(String path) {
		return Identifier.fromNamespaceAndPath("minecraft", path);
	}
}
