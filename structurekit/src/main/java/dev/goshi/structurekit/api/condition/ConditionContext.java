package dev.goshi.structurekit.api.condition;

import dev.goshi.structurekit.api.StructureKitConfig;
import dev.goshi.structurekit.api.blueprint.SkRandom;
import dev.goshi.structurekit.api.inject.VillageType;
import net.minecraft.resources.Identifier;

public interface ConditionContext {
	ConditionPhase phase();

	Identifier dimension();

	Identifier biome();

	boolean biomeHasTag(Identifier tag);

	int x();

	int y();

	int z();

	Difficulty difficulty();

	VillageType villageType();

	Identifier pool();

	long seed();

	boolean isModLoaded(String modId);

	StructureKitConfig config();

	default SkRandom random(long salt) {
		return new SkRandom(SkRandom.mix(seed() ^ SkRandom.mix(salt)));
	}

	static Unavailable unavailable(String fact, ConditionPhase phase) {
		return new Unavailable(fact, phase);
	}

	final class Unavailable extends RuntimeException {
		private final String fact;

		public Unavailable(String fact, ConditionPhase phase) {
			super(fact + " is not known during " + phase, null, false, false);
			this.fact = fact;
		}

		public String fact() { return fact; }
	}
}
