package dev.goshi.structurekit.api.blueprint;

public record EntitySpec(String typeId, double x, double y, double z, float yaw, boolean persistent, NbtData nbt) {
	public EntitySpec(String typeId, double x, double y, double z, float yaw, boolean persistent) {
		this(typeId, x, y, z, yaw, persistent, null);
	}

	public record NbtData(String snbt, int blockX, int blockY, int blockZ) {
		public NbtData offset(int dx, int dy, int dz) {
			return new NbtData(snbt, blockX + dx, blockY + dy, blockZ + dz);
		}
	}

	public EntitySpec at(double x, double y, double z, float yaw, NbtData nbt) {
		return new EntitySpec(typeId, x, y, z, yaw, persistent, nbt);
	}
}
