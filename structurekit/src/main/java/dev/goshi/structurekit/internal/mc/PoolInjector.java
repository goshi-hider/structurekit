package dev.goshi.structurekit.internal.mc;

import com.mojang.datafixers.util.Pair;
import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.internal.condition.Facts;
import dev.goshi.structurekit.internal.SkLog;
import dev.goshi.structurekit.internal.inject.ElementSpec;
import dev.goshi.structurekit.internal.inject.InjectionEngine;
import dev.goshi.structurekit.internal.inject.InjectionPlan;
import dev.goshi.structurekit.internal.inject.InjectionRegistry;
import dev.goshi.structurekit.internal.mixin.SinglePoolElementAccessor;
import dev.goshi.structurekit.internal.mixin.StructureTemplatePoolAccessor;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

public final class PoolInjector {
	private static final Set<StructureTemplatePool> APPLIED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
	private static final Map<Identifier, List<String>> REPORT = new ConcurrentHashMap<>();
	private static volatile boolean loggedDisabled;

	private PoolInjector() {
	}

	public static void register() {
		DynamicRegistrySetupCallback.EVENT.register(view -> view.getOptional(Registries.TEMPLATE_POOL).ifPresent(registry -> {
			InjectionRegistry.global().freeze();
			RegistryEntryAddedCallback.event(registry).register((rawId, id, pool) -> apply(id, pool));
			for (Map.Entry<ResourceKey<StructureTemplatePool>, StructureTemplatePool> e : List.copyOf(registry.entrySet())) {
				apply(e.getKey().identifier(), e.getValue());
			}
		}));
	}

	public static Map<Identifier, List<String>> report() {
		return Map.copyOf(REPORT);
	}

	static void apply(Identifier poolId, StructureTemplatePool pool) {
		List<InjectionPlan> plans = InjectionRegistry.global().forPool(poolId);
		if (plans.isEmpty()) return;
		if (StructureKit.config().disableInjections()) {
			if (!loggedDisabled) {
				loggedDisabled = true;
				SkLog.info("Pool injections are disabled in config/structurekit.json; template pools are left untouched");
			}
			return;
		}
		if (!APPLIED.add(pool)) return;
		try {
			applyNow(poolId, pool, plans);
		} catch (RuntimeException e) {
			SkLog.error("Failed to inject into template pool " + poolId + "; it was left unchanged", e);
		}
	}

	private static void applyNow(Identifier poolId, StructureTemplatePool pool, List<InjectionPlan> plans) {
		StructureTemplatePoolAccessor acc = (StructureTemplatePoolAccessor) pool;
		List<Pair<StructurePoolElement, Integer>> raw = acc.structurekit$getRawTemplates();
		List<InjectionEngine.Entry> existing = new ArrayList<>(raw.size());
		for (Pair<StructurePoolElement, Integer> p : raw) existing.add(entry(p.getFirst(), p.getSecond()));

		Identifier inherited = inheritedProcessors(raw);
		Facts facts = McFacts.poolLoad(poolId);
		InjectionEngine.Result result = InjectionEngine.apply(poolId, existing, plans,
				(spec, source) -> new BlueprintPoolElement(spec, processorsFor(spec, inherited), source, poolId),
				c -> Conditions.evaluate(c, facts));

		List<Pair<StructurePoolElement, Integer>> newRaw = new ArrayList<>(result.entries().size());
		for (InjectionEngine.Entry e : result.entries()) newRaw.add(Pair.of((StructurePoolElement) e.element(), e.weight()));
		ObjectArrayList<StructurePoolElement> templates = acc.structurekit$getTemplates();
		if (result.destructive()) {
			templates.clear();
			for (Pair<StructurePoolElement, Integer> p : newRaw) for (int i = 0; i < p.getSecond(); i++) templates.add(p.getFirst());
		} else {
			for (InjectionEngine.Entry e : result.added()) for (int i = 0; i < e.weight(); i++) templates.add((StructurePoolElement) e.element());
		}
		acc.structurekit$setRawTemplates(newRaw);
		acc.structurekit$setMaxSize(Integer.MIN_VALUE);

		REPORT.put(poolId, result.log());
		for (String line : result.log()) SkLog.debug(() -> "[" + poolId + "] " + line);
		if (result.destructive()) {
			SkLog.warn("Template pool {} was modified destructively (removals/weight changes/replacements) by StructureKit injections; "
					+ "other mods expecting the original elements may be affected:\n  {}", poolId, String.join("\n  ", result.log()));
		} else {
			SkLog.info("Template pool {}: {} StructureKit change(s) applied", poolId, result.log().size());
		}
	}

	private static InjectionEngine.Entry entry(StructurePoolElement element, int weight) {
		if (element instanceof BlueprintPoolElement b) return new InjectionEngine.Entry(element, null, b.spec(), weight, b.source());
		Identifier location = null;
		if (element instanceof SinglePoolElement s) {
			try {
				location = s.getTemplateLocation();
			} catch (RuntimeException ignored) {
			}
		}
		return new InjectionEngine.Entry(element, location, null, weight, null);
	}

	private static Identifier processorsFor(ElementSpec spec, Identifier inherited) {
		return switch (spec.processors().mode()) {
			case NONE -> null;
			case INHERIT -> inherited;
			case EXPLICIT -> spec.processors().id();
		};
	}

	static Identifier inheritedProcessors(List<Pair<StructurePoolElement, Integer>> raw) {
		Map<Identifier, Integer> counts = new LinkedHashMap<>();
		for (Pair<StructurePoolElement, Integer> p : raw) {
			if (p.getFirst() instanceof SinglePoolElement s) {
				((SinglePoolElementAccessor) s).structurekit$getProcessors().unwrapKey()
						.ifPresent(k -> counts.merge(k.identifier(), 1, Integer::sum));
			}
		}
		Identifier best = null;
		int bestCount = 0;
		for (Map.Entry<Identifier, Integer> e : counts.entrySet()) {
			if (e.getValue() > bestCount) {
				best = e.getKey();
				bestCount = e.getValue();
			}
		}
		return best;
	}
}
