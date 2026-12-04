package dev.goshi.structurekit.internal.inject;

import dev.goshi.structurekit.api.inject.InjectionException;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class InjectionRegistry {
	public static final Comparator<InjectionPlan> ORDER =
			Comparator.comparingInt(InjectionPlan::priority).thenComparing(p -> p.id().toString());

	private static final InjectionRegistry GLOBAL = new InjectionRegistry();

	private final List<InjectionPlan> plans = new ArrayList<>();
	private volatile boolean frozen;

	public InjectionRegistry() {
	}

	public static InjectionRegistry global() { return GLOBAL; }

	public synchronized void add(InjectionPlan plan) {
		if (frozen) {
			throw new InjectionException("Cannot register injection " + plan.id()
					+ ": template pools were already loaded (register injections during mod initialisation)");
		}
		for (InjectionPlan p : plans) {
			if (p.id().equals(plan.id())) throw new InjectionException("An injection with id " + plan.id() + " is already registered");
		}
		plans.add(plan);
	}

	public synchronized void freeze() { frozen = true; }

	public boolean isFrozen() { return frozen; }

	public synchronized List<InjectionPlan> all() {
		List<InjectionPlan> copy = new ArrayList<>(plans);
		copy.sort(ORDER);
		return copy;
	}

	public synchronized InjectionPlan find(Identifier id) {
		for (InjectionPlan p : plans) if (p.id().equals(id)) return p;
		return null;
	}

	public synchronized List<InjectionPlan> forPool(Identifier pool) {
		return all().stream().filter(p -> p.touches(pool)).toList();
	}
}
