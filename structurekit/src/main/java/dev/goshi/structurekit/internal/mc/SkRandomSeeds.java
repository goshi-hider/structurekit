package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.api.blueprint.SkRandom;

final class SkRandomSeeds {
	private SkRandomSeeds() {
	}

	static long piece(long structureSeed, int index) {
		return SkRandom.hash(structureSeed, index, 0, 0, 0xCA11BAC);
	}
}
