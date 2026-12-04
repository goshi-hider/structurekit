package dev.goshi.structurekit.api.condition;

import dev.goshi.structurekit.api.StructureKitConfig;
import dev.goshi.structurekit.api.inject.VillageType;
import dev.goshi.structurekit.internal.SkLog;
import dev.goshi.structurekit.internal.condition.ConditionRegistry;
import net.minecraft.resources.Identifier;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class Conditions {
	public static final Identifier OVERWORLD = Identifier.withDefaultNamespace("overworld");
	public static final Identifier THE_NETHER = Identifier.withDefaultNamespace("the_nether");
	public static final Identifier THE_END = Identifier.withDefaultNamespace("the_end");

	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private Conditions() {
	}

	public enum Result {
		TRUE,
		FALSE,
		UNKNOWN;

		static Result of(boolean b) { return b ? TRUE : FALSE; }
	}

	public static Result evaluate(Condition condition, ConditionContext ctx) {
		if (condition == null) return Result.TRUE;
		switch (condition) {
			case AllOf all -> {
				Result r = Result.TRUE;
				for (Condition c : all.parts()) {
					Result p = evaluate(c, ctx);
					if (p == Result.FALSE) return Result.FALSE;
					if (p == Result.UNKNOWN) r = Result.UNKNOWN;
				}
				return r;
			}
			case AnyOf any -> {
				Result r = Result.FALSE;
				for (Condition c : any.parts()) {
					Result p = evaluate(c, ctx);
					if (p == Result.TRUE) return Result.TRUE;
					if (p == Result.UNKNOWN) r = Result.UNKNOWN;
				}
				return r;
			}
			case Not not -> {
				Result p = evaluate(not.inner(), ctx);
				return p == Result.UNKNOWN ? p : p == Result.TRUE ? Result.FALSE : Result.TRUE;
			}
			case Described d -> {
				return evaluate(d.inner(), ctx);
			}
			case Named named -> {
				Condition target = ConditionRegistry.global().find(named.id()).orElse(null);
				if (target == null) {
					if (WARNED.add("missing:" + named.id())) SkLog.warn("Condition {} is not registered; treating it as false", named.id());
					return Result.FALSE;
				}
				return evaluate(target, ctx);
			}
			default -> {
				try {
					return Result.of(condition.test(ctx));
				} catch (ConditionContext.Unavailable u) {
					return Result.UNKNOWN;
				} catch (RuntimeException e) {
					if (WARNED.add("throw:" + condition.describe() + ":" + e.getClass().getName())) {
						SkLog.error("Condition '" + condition.describe() + "' threw; treating it as false", e);
					}
					return Result.FALSE;
				}
			}
		}
	}

	public static Condition always() { return named("always", ctx -> true); }

	public static Condition never() { return named("never", ctx -> false); }

	public static Condition allOf(Condition... parts) { return new AllOf(checked(parts)); }

	public static Condition anyOf(Condition... parts) { return new AnyOf(checked(parts)); }

	public static Condition not(Condition condition) {
		if (condition == null) throw new IllegalArgumentException("not(null)");
		return new Not(condition);
	}

	public static Condition named(String description, Condition condition) {
		return new Described(description, condition);
	}

	public static Condition register(Identifier id, Condition condition) {
		ConditionRegistry.global().add(id, condition);
		return condition;
	}

	public static Condition ref(Identifier id) {
		if (id == null) throw new IllegalArgumentException("ref(null)");
		return new Named(id);
	}

	public static Condition biome(Identifier... biomes) {
		Set<Identifier> set = Set.of(nonEmpty(biomes, "biome"));
		return named("biome in " + set, ctx -> set.contains(ctx.biome()));
	}

	public static Condition biomeTag(Identifier... tags) {
		List<Identifier> list = List.of(nonEmpty(tags, "biomeTag"));
		return named("biome tag " + list, ctx -> {
			for (Identifier t : list) if (ctx.biomeHasTag(t)) return true;
			return false;
		});
	}

	public static Condition dimension(Identifier... dimensions) {
		Set<Identifier> set = Set.of(nonEmpty(dimensions, "dimension"));
		return named("dimension in " + set, ctx -> set.contains(ctx.dimension()));
	}

	public static Condition modLoaded(String modId) {
		if (modId == null || modId.isBlank()) throw new IllegalArgumentException("modLoaded needs a mod id");
		return named("mod " + modId + " loaded", ctx -> ctx.isModLoaded(modId));
	}

	public static Condition configFlag(String name, BooleanSupplier flag) {
		if (flag == null) throw new IllegalArgumentException("configFlag needs a supplier");
		return named("config " + name, ctx -> flag.getAsBoolean());
	}

	public static Condition structureKitConfig(String name, Predicate<StructureKitConfig> test) {
		if (test == null) throw new IllegalArgumentException("structureKitConfig needs a predicate");
		return named("structurekit config " + name, ctx -> test.test(ctx.config()));
	}

	public static Condition chance(double probability) {
		return chance(probability, Double.doubleToLongBits(probability));
	}

	public static Condition chance(double probability, long salt) {
		if (!(probability >= 0 && probability <= 1)) throw new IllegalArgumentException("chance must be within 0..1, got " + probability);
		return named("chance " + probability, ctx -> ctx.random(salt ^ 0xC4A2CEL).chance(probability));
	}

	public static Condition difficulty(Difficulty... difficulties) {
		Set<Difficulty> set = EnumSet.copyOf(Arrays.asList(nonEmpty(difficulties, "difficulty")));
		return named("difficulty in " + set, ctx -> set.contains(ctx.difficulty()));
	}

	public static Condition difficultyAtLeast(Difficulty min) {
		if (min == null) throw new IllegalArgumentException("difficultyAtLeast(null)");
		return named("difficulty >= " + min, ctx -> ctx.difficulty().atLeast(min));
	}

	public static Condition villageVariant(VillageType... variants) {
		Set<VillageType> set = EnumSet.copyOf(Arrays.asList(nonEmpty(variants, "villageVariant")));
		return named("village variant in " + set, ctx -> {
			VillageType t;
			try {
				t = ctx.villageType();
			} catch (ConditionContext.Unavailable u) {
				if (ctx.phase() == ConditionPhase.STRUCTURE_START) return false;
				throw u;
			}
			return t != null && set.contains(t);
		});
	}

	public static Condition yBetween(int min, int max) {
		if (max < min) throw new IllegalArgumentException("yBetween: max < min");
		return named("y in " + min + ".." + max, ctx -> ctx.y() >= min && ctx.y() <= max);
	}

	private static boolean decided(Condition c, ConditionContext ctx) {
		Result r = evaluate(c, ctx);
		if (r == Result.UNKNOWN) throw ConditionContext.unavailable("a fact needed by " + c.describe(), ctx.phase());
		return r == Result.TRUE;
	}

	private static <T> T[] nonEmpty(T[] values, String what) {
		if (values == null || values.length == 0) throw new IllegalArgumentException(what + "(...) needs at least one value");
		for (T v : values) if (v == null) throw new IllegalArgumentException(what + "(...) got a null value");
		return values;
	}

	private static List<Condition> checked(Condition[] parts) {
		for (Condition c : parts) if (c == null) throw new IllegalArgumentException("A condition combinator got a null part");
		return List.of(parts);
	}

	private record AllOf(List<Condition> parts) implements Condition {
		@Override
		public boolean test(ConditionContext ctx) { return decided(this, ctx); }

		@Override
		public String describe() { return "allOf(" + parts.stream().map(Condition::describe).collect(Collectors.joining(", ")) + ")"; }
	}

	private record AnyOf(List<Condition> parts) implements Condition {
		@Override
		public boolean test(ConditionContext ctx) { return decided(this, ctx); }

		@Override
		public String describe() { return "anyOf(" + parts.stream().map(Condition::describe).collect(Collectors.joining(", ")) + ")"; }
	}

	private record Not(Condition inner) implements Condition {
		@Override
		public boolean test(ConditionContext ctx) { return decided(this, ctx); }

		@Override
		public String describe() { return "not(" + inner.describe() + ")"; }
	}

	private record Named(Identifier id) implements Condition {
		@Override
		public boolean test(ConditionContext ctx) { return decided(this, ctx); }

		@Override
		public String describe() { return "ref " + id; }
	}

	private record Described(String description, Condition inner) implements Condition {
		@Override
		public boolean test(ConditionContext ctx) { return inner.test(ctx); }

		@Override
		public String describe() { return description; }
	}
}
