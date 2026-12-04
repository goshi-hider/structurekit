package dev.goshi.structurekit.internal.structure;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.EntitySpec;

public final class ClippedBlockWorld implements BlockWorld {
	private final BlockWorld inner;
	private final Box clip;

	public ClippedBlockWorld(BlockWorld inner, Box clip) {
		this.inner = inner;
		this.clip = clip;
	}

	@Override public int minY() { return inner.minY(); }
	@Override public int maxYExclusive() { return inner.maxYExclusive(); }
	@Override public boolean isAir(int x, int y, int z) { return inner.isAir(x, y, z); }
	@Override public boolean isLiquid(int x, int y, int z) { return inner.isLiquid(x, y, z); }
	@Override public boolean isSolidGround(int x, int y, int z) { return inner.isSolidGround(x, y, z); }

	@Override
	public void setBlock(int x, int y, int z, BlockDef def, boolean waterlog) {
		if (clip.contains(x, y, z)) inner.setBlock(x, y, z, def, waterlog);
	}

	@Override
	public void setBlockEntity(int x, int y, int z, BlockEntityData data, long lootSeed) {
		if (clip.contains(x, y, z)) inner.setBlockEntity(x, y, z, data, lootSeed);
	}

	@Override
	public void addEntity(EntitySpec spec, double x, double y, double z, float yaw) {
		if (clip.contains((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z))) inner.addEntity(spec, x, y, z, yaw);
	}

	@Override
	public void addEntity(EntitySpec spec, double x, double y, double z, float yaw, dev.goshi.structurekit.api.blueprint.Rot rot, dev.goshi.structurekit.api.blueprint.Mirror mirror) {
		if (clip.contains((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z))) inner.addEntity(spec, x, y, z, yaw, rot, mirror);
	}
}
