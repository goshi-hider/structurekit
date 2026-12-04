package dev.goshi.structurekit.api.processor;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import net.minecraft.resources.Identifier;

public interface ProcessorContext {
	Identifier blueprintId();

	int x();

	int y();

	int z();

	int localX();

	int localY();

	int localZ();

	long seed();

	BlockDef original();

	double roll();

	double roll2();
}
