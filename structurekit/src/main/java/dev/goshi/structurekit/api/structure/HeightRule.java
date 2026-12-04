package dev.goshi.structurekit.api.structure;

public sealed interface HeightRule {
	record Surface(boolean oceanFloor, int offset) implements HeightRule {}

	record FixedRange(int minY, int maxY) implements HeightRule {}

	record BelowSurface(int minDepth, int maxDepth) implements HeightRule {}

	record CavernFloor(int minY, int maxY) implements HeightRule {}

	record CavernCeiling(int minY, int maxY) implements HeightRule {}

	static HeightRule surface() { return new Surface(false, 0); }

	static HeightRule surface(int offset) { return new Surface(false, offset); }

	static HeightRule oceanFloor() { return new Surface(true, 0); }

	static HeightRule fixedY(int minY, int maxY) { return new FixedRange(minY, maxY); }

	static HeightRule belowSurface(int minDepth, int maxDepth) { return new BelowSurface(minDepth, maxDepth); }

	static HeightRule cavernFloor(int minY, int maxY) { return new CavernFloor(minY, maxY); }

	static HeightRule cavernCeiling(int minY, int maxY) { return new CavernCeiling(minY, maxY); }

	static HeightRule netherFloor() { return new CavernFloor(33, 110); }

	static HeightRule netherCeiling() { return new CavernCeiling(40, 120); }

	default String problem() {
		return switch (this) {
			case Surface s -> null;
			case FixedRange r -> r.maxY() < r.minY() ? "maxY (" + r.maxY() + ") < minY (" + r.minY() + ")" : null;
			case BelowSurface b -> b.minDepth() < 0 || b.maxDepth() < b.minDepth() ? "depths must satisfy 0 <= minDepth <= maxDepth, got " + b.minDepth() + ".." + b.maxDepth() : null;
			case CavernFloor c -> c.maxY() < c.minY() ? "maxY (" + c.maxY() + ") < minY (" + c.minY() + ")" : null;
			case CavernCeiling c -> c.maxY() < c.minY() ? "maxY (" + c.maxY() + ") < minY (" + c.minY() + ")" : null;
		};
	}
}
