package dev.goshi.structurekit.api.inject;

import dev.goshi.structurekit.internal.inject.InjectionPlan;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class Injection {
	private final InjectionPlan plan;

	Injection(InjectionPlan plan) {
		this.plan = plan;
	}

	public static Injection of(InjectionPlan plan) {
		return new Injection(plan);
	}

	public Identifier id() { return plan.id(); }

	public int priority() { return plan.priority(); }

	public Set<Identifier> pools() { return plan.pools(); }

	public List<String> describe() {
		List<String> out = new ArrayList<>();
		for (Identifier pool : plan.pools()) {
			for (InjectionPlan.PoolOp op : plan.ops().getOrDefault(pool, List.of())) {
				out.add(pool + ": " + switch (op) {
					case InjectionPlan.Remove r -> "remove " + r.location();
					case InjectionPlan.SetWeight w -> "weight " + w.weight() + " for " + w.location();
					case InjectionPlan.Replace r -> "replace " + r.location() + " with " + r.spec().describe() + when(r.condition());
				});
			}
			for (InjectionPlan.Add a : plan.adds().getOrDefault(pool, List.of())) {
				out.add(pool + ": add " + a.spec().describe() + " weight " + a.weight() + when(a.condition()));
			}
		}
		for (String n : plan.notes()) out.add("note: " + n);
		return out;
	}

	private static String when(dev.goshi.structurekit.api.condition.Condition c) {
		return c == null ? "" : " when " + c.describe();
	}
}
