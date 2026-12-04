package dev.goshi.structurekit.api.inject;

public final class OutpostPools {
	private OutpostPools() {
	}

	public static PoolTarget features() {
		return new PoolTarget(Pools.mc("pillager_outpost/features"), Pools.FEATURE, PoolTarget.DefaultAttach.BOTTOM_CENTER, null, null);
	}
}
