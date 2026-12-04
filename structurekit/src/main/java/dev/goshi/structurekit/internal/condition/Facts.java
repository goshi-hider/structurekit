package dev.goshi.structurekit.internal.condition;

import dev.goshi.structurekit.api.StructureKitConfig;
import dev.goshi.structurekit.api.condition.ConditionContext;
import dev.goshi.structurekit.api.condition.ConditionPhase;
import dev.goshi.structurekit.api.condition.Difficulty;
import dev.goshi.structurekit.api.inject.VillageType;
import net.minecraft.resources.Identifier;

import java.util.function.Predicate;
import java.util.function.Supplier;

public final class Facts implements ConditionContext {
	private final ConditionPhase phase;
	private Identifier dimension;
	private Supplier<Identifier> biome;
	private Predicate<Identifier> biomeTags;
	private int[] pos;
	private Supplier<Difficulty> difficulty;
	private Identifier pool;
	private boolean poolKnown;
	private Long seed;
	private Predicate<String> mods = m -> false;
	private StructureKitConfig config = StructureKitConfig.DEFAULTS;

	public Facts(ConditionPhase phase) {
		this.phase = phase;
	}

	public Facts dimension(Identifier dimension) { this.dimension = dimension; return this; }

	public Facts biome(Supplier<Identifier> biome, Predicate<Identifier> tags) { this.biome = biome; this.biomeTags = tags; return this; }

	public Facts pos(int x, int y, int z) { this.pos = new int[]{x, y, z}; return this; }

	public Facts difficulty(Supplier<Difficulty> difficulty) { this.difficulty = difficulty; return this; }

	public Facts pool(Identifier pool) { this.pool = pool; this.poolKnown = true; return this; }

	public Facts seed(long seed) { this.seed = seed; return this; }

	public Facts mods(Predicate<String> mods) { this.mods = mods; return this; }

	public Facts config(StructureKitConfig config) { this.config = config; return this; }

	@Override
	public ConditionPhase phase() { return phase; }

	@Override
	public Identifier dimension() { return need(dimension, "dimension"); }

	@Override
	public Identifier biome() {
		Identifier b = biome == null ? null : biome.get();
		return need(b, "biome");
	}

	@Override
	public boolean biomeHasTag(Identifier tag) {
		return need(biomeTags, "biome").test(tag);
	}

	@Override
	public int x() { return need(pos, "position")[0]; }

	@Override
	public int y() { return need(pos, "position")[1]; }

	@Override
	public int z() { return need(pos, "position")[2]; }

	@Override
	public Difficulty difficulty() {
		Difficulty d = difficulty == null ? null : difficulty.get();
		return need(d, "difficulty");
	}

	@Override
	public VillageType villageType() {
		if (!poolKnown) throw ConditionContext.unavailable("village variant", phase);
		return VillageType.fromPool(pool);
	}

	@Override
	public Identifier pool() {
		if (!poolKnown) throw ConditionContext.unavailable("pool", phase);
		return pool;
	}

	@Override
	public long seed() { return need(seed, "seed"); }

	@Override
	public boolean isModLoaded(String modId) { return mods.test(modId); }

	@Override
	public StructureKitConfig config() { return config; }

	private <T> T need(T value, String fact) {
		if (value == null) throw ConditionContext.unavailable(fact, phase);
		return value;
	}
}
