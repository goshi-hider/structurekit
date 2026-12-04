package dev.goshi.structurekit.internal.inject;

import dev.goshi.structurekit.api.condition.Condition;
import dev.goshi.structurekit.api.condition.Conditions;
import java.util.function.Function;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

public final class InjectionEngine {
	public record Entry(Object element, Identifier location, ElementSpec spec, int weight, Identifier source) {}

	public record Result(List<Entry> entries, boolean destructive, List<Entry> added, List<String> log) {}

	private InjectionEngine() {
	}

	public static Result apply(Identifier pool, List<Entry> existing, List<InjectionPlan> plans,
							   BiFunction<ElementSpec, Identifier, Object> factory) {
		return apply(pool, existing, plans, factory, c -> Conditions.Result.TRUE);
	}

	public static Result apply(Identifier pool, List<Entry> existing, List<InjectionPlan> plans,
							   BiFunction<ElementSpec, Identifier, Object> factory, Function<Condition, Conditions.Result> check) {
		List<Entry> entries = new ArrayList<>(existing);
		List<Entry> added = new ArrayList<>();
		List<String> log = new ArrayList<>();
		boolean destructive = false;

		List<InjectionPlan> active = new ArrayList<>();
		for (InjectionPlan plan : plans) {
			if (plan.condition() != null && plan.touches(pool) && check.apply(plan.condition()) == Conditions.Result.FALSE) {
				log.add(plan.id() + ": skipped for " + pool + ", condition is false (" + plan.condition().describe() + ")");
				continue;
			}
			active.add(plan);
		}

		for (InjectionPlan plan : active) {
			for (InjectionPlan.PoolOp op : plan.ops().getOrDefault(pool, List.of())) {
				if (op instanceof InjectionPlan.Replace r && r.condition() != null && check.apply(r.condition()) == Conditions.Result.FALSE) {
					log.add(plan.id() + ": replace " + r.location() + " skipped, condition is false (" + r.condition().describe() + ")");
					continue;
				}
				int matched = 0;
				for (int i = 0; i < entries.size(); i++) {
					Entry e = entries.get(i);
					if (e.location() == null || !e.location().equals(op.location())) continue;
					matched++;
					switch (op) {
						case InjectionPlan.Remove r -> entries.remove(i--);
						case InjectionPlan.SetWeight w -> entries.set(i, new Entry(e.element(), e.location(), e.spec(), w.weight(), e.source()));
						case InjectionPlan.Replace r -> {
							int weight = r.weight() > 0 ? r.weight() : e.weight();
							Entry repl = new Entry(factory.apply(r.spec(), plan.id()), null, r.spec(), weight, plan.id());
							entries.set(i, repl);
							added.add(repl);
						}
					}
				}
				destructive |= matched > 0;
				String what = switch (op) {
					case InjectionPlan.Remove r -> "removed";
					case InjectionPlan.SetWeight w -> "set weight " + w.weight() + " of";
					case InjectionPlan.Replace r -> "replaced with " + r.spec().blueprintId();
				};
				log.add(plan.id() + ": " + what + " " + op.location() + (matched == 0 ? " - NO MATCH in " + pool : " (" + matched + " element(s))"));
			}
		}

		for (InjectionPlan plan : active) {
			for (InjectionPlan.Add add : plan.adds().getOrDefault(pool, List.of())) {
				if (add.condition() != null && check.apply(add.condition()) == Conditions.Result.FALSE) {
					log.add(plan.id() + ": " + add.spec().blueprintId() + " not added to " + pool + ", condition is false (" + add.condition().describe() + ")");
					continue;
				}
				Entry dup = null;
				for (Entry e : entries) {
					if (add.spec().equals(e.spec())) {
						dup = e;
						break;
					}
				}
				if (dup != null) {
					log.add(plan.id() + ": " + add.spec().blueprintId() + " already present in " + pool
							+ (dup.source() != null && !dup.source().equals(plan.id()) ? " (added by " + dup.source() + ")" : "") + ", skipped");
					continue;
				}
				Entry e = new Entry(factory.apply(add.spec(), plan.id()), null, add.spec(), add.weight(), plan.id());
				entries.add(e);
				added.add(e);
				log.add(plan.id() + ": added " + add.spec().describe() + " weight " + add.weight());
			}
		}
		return new Result(List.copyOf(entries), destructive, List.copyOf(added), List.copyOf(log));
	}
}
