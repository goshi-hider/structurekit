package dev.goshi.structurekit.api.inject;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.condition.ConditionPhase;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.internal.condition.Facts;
import dev.goshi.structurekit.internal.inject.InjectionEngine;
import dev.goshi.structurekit.internal.inject.InjectionPlan;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dev.goshi.structurekit.api.inject.InjectionTest.blueprints;
import static dev.goshi.structurekit.api.inject.InjectionTest.house;
import static dev.goshi.structurekit.api.inject.InjectionTest.id;
import static dev.goshi.structurekit.api.inject.InjectionTest.vanillaPool;
import static org.junit.jupiter.api.Assertions.*;

class InjectionConditionTest {
	static final Identifier PLAINS_HOUSES = Identifier.withDefaultNamespace("village/plains/houses");
	static final Identifier SNOWY_HOUSES = Identifier.withDefaultNamespace("village/snowy/houses");

	static InjectionEngine.Result run(Identifier pool, InjectionPlan plan) {
		Facts f = new Facts(ConditionPhase.POOL_LOAD).pool(pool);
		return InjectionEngine.apply(pool, vanillaPool(), List.of(plan), (spec, src) -> "bp:" + spec.blueprintId(), c -> Conditions.evaluate(c, f));
	}

	@Test
	void poolTimeConditionsDecideWhichPoolsGetTheEntry() {
		Blueprint h = house("igloo_house");
		InjectionPlan plan = new InjectionBuilder(id("cold_only")).into(VillagePools.houses(VillageType.ALL))
				.add(h, 3, o -> o.when(Conditions.villageVariant(VillageType.SNOWY)))
				.plan(blueprints(h));
		assertEquals(1, run(SNOWY_HOUSES, plan).added().size());
		InjectionEngine.Result plains = run(PLAINS_HOUSES, plan);
		assertEquals(0, plains.added().size());
		assertTrue(plains.log().get(0).contains("condition is false"), plains.log().toString());
	}

	@Test
	void worldConditionsAreKeptForPlacementTime() {
		Blueprint h = house("forest_house");
		InjectionPlan plan = new InjectionBuilder(id("forest")).into(VillagePools.houses(VillageType.PLAINS))
				.when(Conditions.biomeTag(Identifier.withDefaultNamespace("is_forest")))
				.add(h, 3).plan(blueprints(h));
		InjectionEngine.Result r = run(PLAINS_HOUSES, plan);
		assertEquals(1, r.added().size(), "UNKNOWN at pool load keeps the entry");
		assertNotNull(plan.conditionFor(r.added().get(0).spec()), "the element can find its condition again by spec");
		assertTrue(plan.adds().get(PLAINS_HOUSES).get(0).condition().describe().contains("is_forest"));
	}

	@Test
	void injectionWideConditionAlsoGatesDestructiveOps() {
		Blueprint h = house("modded_house");
		InjectionPlan plan = new InjectionBuilder(id("needs_mod")).into(Pools.of(PLAINS_HOUSES, Pools.BUILDING_ENTRANCE))
				.when(Conditions.modLoaded("some_missing_mod"))
				.removeTemplates(id("a")).add(h, 2).plan(blueprints(h));
		InjectionEngine.Result r = run(PLAINS_HOUSES, plan);
		assertFalse(r.destructive());
		assertEquals(0, r.added().size());
		assertEquals(4, r.entries().size());
	}

	@Test
	void injectionAndEntryConditionsCombine() {
		Blueprint h = house("combo");
		InjectionPlan plan = new InjectionBuilder(id("combo")).into(VillagePools.houses(VillageType.SNOWY))
				.when(Conditions.always())
				.add(h, 1, o -> o.when(Conditions.never()))
				.plan(blueprints(h));
		assertEquals(0, run(SNOWY_HOUSES, plan).added().size());
		assertTrue(plan.adds().get(SNOWY_HOUSES).get(0).condition().describe().startsWith("allOf("));
		assertThrows(InjectionException.class, () -> new InjectionBuilder(id("x")).when(null));
	}
}
