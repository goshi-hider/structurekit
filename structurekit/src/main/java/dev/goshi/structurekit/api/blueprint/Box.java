package dev.goshi.structurekit.api.blueprint;

public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
	public static Box ofChunk(int chunkX, int chunkZ, int minY, int maxY) {
		return new Box(chunkX << 4, minY, chunkZ << 4, (chunkX << 4) + 15, maxY, (chunkZ << 4) + 15);
	}

	public static Box unbounded() {
		int m = 30_000_000;
		return new Box(-m, -4096, -m, m, 4096, m);
	}

	public boolean contains(int x, int y, int z) {
		return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
	}

	public boolean contains(Box o) {
		return o.minX >= minX && o.maxX <= maxX && o.minY >= minY && o.maxY <= maxY && o.minZ >= minZ && o.maxZ <= maxZ;
	}

	public Box intersection(Box o) {
		int a = Math.max(minX, o.minX), b = Math.max(minY, o.minY), c = Math.max(minZ, o.minZ);
		int d = Math.min(maxX, o.maxX), e = Math.min(maxY, o.maxY), f = Math.min(maxZ, o.maxZ);
		return (a > d || b > e || c > f) ? null : new Box(a, b, c, d, e, f);
	}
}
