package dev.goshi.structurekit.internal.inject;

import dev.goshi.structurekit.api.condition.Condition;

import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public record InjectionPlan(Identifier id, int priority, Condition condition, Map<Identifier, List<Add>> adds, Map<Identifier, List<PoolOp>> ops, List<String> notes) {
	public record Add(ElementSpec spec, int weight, Condition condition, List<dev.goshi.structurekit.api.processor.BlockProcessor> processors) {
		public Add {
			processors = processors == null ? List.of() : List.copyOf(processors);
		}

		public Add(ElementSpec spec, int weight, Condition condition) { this(spec, weight, condition, List.of()); }

		public Add(ElementSpec spec, int weight) { this(spec, weight, null); }
	}

	public sealed interface PoolOp permits Remove, SetWeight, Replace {
		Identifier location();
	}

	public record Remove(Identifier location) implements PoolOp {}

	public record SetWeight(Identifier location, int weight) implements PoolOp {}

	public record Replace(Identifier location, ElementSpec spec, int weight, Condition condition, List<dev.goshi.structurekit.api.processor.BlockProcessor> processors) implements PoolOp {
		public Replace {
			processors = processors == null ? List.of() : List.copyOf(processors);
		}

		public Replace(Identifier location, ElementSpec spec, int weight, Condition condition) { this(location, spec, weight, condition, List.of()); }

		public Replace(Identifier location, ElementSpec spec, int weight) { this(location, spec, weight, null); }
	}

	public InjectionPlan(Identifier id, int priority, Map<Identifier, List<Add>> adds, Map<Identifier, List<PoolOp>> ops, List<String> notes) {
		this(id, priority, null, adds, ops, notes);
	}

	public InjectionPlan {
		adds = Map.copyOf(adds);
		ops = Map.copyOf(ops);
		notes = List.copyOf(notes);
	}

	public Set<Identifier> pools() {
		Set<Identifier> s = new TreeSet<>(java.util.Comparator.comparing(Identifier::toString));
		s.addAll(adds.keySet());
		s.addAll(ops.keySet());
		return s;
	}

	public Condition conditionFor(ElementSpec spec) {
		for (List<Add> list : adds.values()) for (Add a : list) if (a.spec().equals(spec)) return a.condition();
		for (List<PoolOp> list : ops.values()) for (PoolOp op : list) if (op instanceof Replace r && r.spec().equals(spec)) return r.condition();
		return null;
	}

	public List<dev.goshi.structurekit.api.processor.BlockProcessor> processorsFor(ElementSpec spec) {
		for (List<Add> list : adds.values()) for (Add a : list) if (a.spec().equals(spec)) return a.processors();
		for (List<PoolOp> list : ops.values()) for (PoolOp op : list) if (op instanceof Replace r && r.spec().equals(spec)) return r.processors();
		return List.of();
	}

	public boolean touches(Identifier pool) {
		return adds.containsKey(pool) || ops.containsKey(pool);
	}
}
