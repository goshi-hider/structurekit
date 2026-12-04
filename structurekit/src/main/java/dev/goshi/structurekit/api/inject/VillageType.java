package dev.goshi.structurekit.api.inject;

import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Palettes;

import java.util.List;

public enum VillageType {
	PLAINS("plains", Palettes.VILLAGE_PLAINS),
	DESERT("desert", Palettes.VILLAGE_DESERT),
	SAVANNA("savanna", Palettes.VILLAGE_SAVANNA),
	SNOWY("snowy", Palettes.VILLAGE_SNOWY),
	TAIGA("taiga", Palettes.VILLAGE_TAIGA);

	public static final List<VillageType> ALL = List.of(values());

	private final String path;
	private final Palette palette;

	VillageType(String path, Palette palette) {
		this.path = path;
		this.palette = palette;
	}

	public String path() { return path; }

	public Palette palette() { return palette; }

	public static VillageType fromPool(net.minecraft.resources.Identifier pool) {
		if (pool == null) return null;
		String p = pool.getPath();
		if (!p.startsWith("village/")) return null;
		int end = p.indexOf('/', 8);
		String variant = end < 0 ? p.substring(8) : p.substring(8, end);
		for (VillageType t : values()) if (t.path.equals(variant)) return t;
		return null;
	}
}
