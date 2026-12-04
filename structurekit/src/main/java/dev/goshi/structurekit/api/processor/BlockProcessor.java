package dev.goshi.structurekit.api.processor;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;

@FunctionalInterface
public interface BlockProcessor {
	BlockDef process(ProcessorContext ctx, BlockDef block);

	default BlockEntityData blockEntity(ProcessorContext ctx, BlockDef block, BlockEntityData current) {
		return current;
	}

	default String describe() {
		return getClass().getSimpleName();
	}
}
