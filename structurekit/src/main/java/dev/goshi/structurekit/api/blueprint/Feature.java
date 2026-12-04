package dev.goshi.structurekit.api.blueprint;

@FunctionalInterface
public interface Feature {
	void build(BuildContext c, int x, int y, int z, Facing facing);
}
