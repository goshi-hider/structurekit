package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.*;

public final class MapWorldAccess implements BlockWorld {
	public final MapWorld world = new MapWorld();
	@Override public int minY() { return world.minY(); }
	@Override public int maxYExclusive() { return world.maxYExclusive(); }
	@Override public boolean isAir(int x, int y, int z) { return world.isAir(x, y, z); }
	@Override public boolean isLiquid(int x, int y, int z) { return world.isLiquid(x, y, z); }
	@Override public boolean isSolidGround(int x, int y, int z) { return world.isSolidGround(x, y, z); }
	@Override public void setBlock(int x, int y, int z, BlockDef d, boolean w) { world.setBlock(x, y, z, d, w); }
	@Override public void setBlockEntity(int x, int y, int z, BlockEntityData d, long s) { world.setBlockEntity(x, y, z, d, s); }
	@Override public void addEntity(EntitySpec s, double x, double y, double z, float yaw) { world.addEntity(s, x, y, z, yaw); }
}
