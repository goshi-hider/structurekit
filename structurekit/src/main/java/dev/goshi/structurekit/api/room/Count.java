package dev.goshi.structurekit.api.room;

public record Count(int min, int max) {
	public Count {
		if (min < 0 || max < min) throw new IllegalArgumentException("Count needs 0 <= min <= max, got " + min + ".." + max);
	}

	public static Count exactly(int n) { return new Count(n, n); }

	public static Count atLeast(int n) { return new Count(n, Integer.MAX_VALUE); }

	public static Count atMost(int n) { return new Count(0, n); }

	public static Count between(int min, int max) { return new Count(min, max); }

	public boolean contains(int n) { return n >= min && n <= max; }

	@Override
	public String toString() {
		if (min == max) return "exactly " + min;
		if (max == Integer.MAX_VALUE) return "at least " + min;
		if (min == 0) return "at most " + max;
		return min + ".." + max;
	}
}
