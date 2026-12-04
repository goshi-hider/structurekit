package dev.goshi.structurekit.api.blueprint;

public final class SkRandom {
	private long state;

	public SkRandom(long seed) {
		this.state = seed;
	}

	public static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}

	public static long hash(long seed, int x, int y, int z, int salt) {
		long h = mix(seed + 0x9E3779B97F4A7C15L * (salt + 1L));
		h = mix(h ^ (x * 0xC2B2AE3D27D4EB4FL));
		h = mix(h ^ (y * 0x165667B19E3779F9L));
		h = mix(h ^ (z * 0x27D4EB2F165667C5L));
		return h;
	}

	public long nextLong() {
		state += 0x9E3779B97F4A7C15L;
		return mix(state);
	}

	public int nextInt(int bound) {
		if (bound <= 0) throw new IllegalArgumentException("bound must be positive: " + bound);
		return (int) ((nextLong() >>> 33) % bound);
	}

	public int nextInt(int min, int max) {
		if (max < min) throw new IllegalArgumentException("max < min");
		return min + nextInt(max - min + 1);
	}

	public double nextDouble() {
		return (nextLong() >>> 11) * 0x1.0p-53;
	}

	public boolean chance(double probability) {
		return nextDouble() < probability;
	}

	public SkRandom fork(long salt) {
		return new SkRandom(mix(state ^ mix(salt)));
	}
}
