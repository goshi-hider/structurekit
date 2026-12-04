package dev.goshi.structurekit.api.inject;

import dev.goshi.structurekit.api.blueprint.Palette;
import net.minecraft.resources.Identifier;

public record PoolTarget(Identifier pool, Identifier jigsawName, DefaultAttach defaultAttach, Palette palette, Identifier villagerPool) {
	public enum DefaultAttach {
		FIRST_CONNECTOR,
		BOTTOM_CENTER
	}

	public PoolTarget {
		if (pool == null || jigsawName == null || defaultAttach == null) throw new InjectionException("PoolTarget needs a pool, a jigsaw name and a default attach mode");
	}

	public PoolTarget withPalette(Palette palette) {
		return new PoolTarget(pool, jigsawName, defaultAttach, palette, villagerPool);
	}

	public PoolTarget withDefaultAttach(DefaultAttach attach) {
		return new PoolTarget(pool, jigsawName, attach, palette, villagerPool);
	}
}
