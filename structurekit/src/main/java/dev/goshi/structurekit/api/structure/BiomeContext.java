package dev.goshi.structurekit.api.structure;

import net.minecraft.resources.Identifier;

public interface BiomeContext {
	Identifier id();

	boolean hasTag(Identifier tag);
}
