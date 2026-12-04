package dev.goshi.structurekit.api.structure;

import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.SkRandom;
import net.minecraft.resources.Identifier;

import java.util.Optional;

public interface GenerationCallbackContext {
	Identifier structureId();

	Box chunkBox();

	BlockWorld world();

	long seed();

	default SkRandom random() {
		return new SkRandom(seed());
	}

	<T> Optional<T> platform(Class<T> type);
}
