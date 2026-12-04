package dev.goshi.structurekit.api.blueprint;

public enum SlabType {
	BOTTOM,
	TOP,
	DOUBLE;

	public String value() { return name().toLowerCase(java.util.Locale.ROOT); }
}
