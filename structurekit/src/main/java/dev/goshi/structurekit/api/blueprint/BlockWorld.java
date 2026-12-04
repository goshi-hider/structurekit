package dev.goshi.structurekit.api.blueprint;

public interface BlockWorld {
	int minY();

	int maxYExclusive();

	boolean isAir(int x, int y, int z);

	boolean isLiquid(int x, int y, int z);

	boolean isSolidGround(int x, int y, int z);

	void setBlock(int x, int y, int z, BlockDef def, boolean waterlog);

	void setBlockEntity(int x, int y, int z, BlockEntityData data, long lootSeed);

	void addEntity(EntitySpec spec, double x, double y, double z, float yaw);

	default void addEntity(EntitySpec spec, double x, double y, double z, float yaw, Rot rotation, Mirror mirror) {
		addEntity(spec, x, y, z, yaw);
	}
}
