package dev.goshi.structurekit.api.inject;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.ConnectorType;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.inject.ElementSpec;
import dev.goshi.structurekit.internal.inject.InjectionEngine;
import dev.goshi.structurekit.internal.inject.InjectionPlan;
import dev.goshi.structurekit.internal.inject.InjectionRegistry;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class InjectionTest {
	static Identifier id(String p) { return Identifier.fromNamespaceAndPath("test", p); }

	static final Identifier POOL = id("pool");
	static final PoolTarget TARGET = Pools.of(POOL, id("link"));

	static Blueprint house(String name) {
		return Blueprint.builder(id(name), 5, 4, 5).palette(Palettes.VILLAGE_PLAINS)
				.fill(0, 0, 0, 4, 0, 4, Role.FLOOR)
				.connector("door", ConnectorType.DOOR, 2, 1, 0, Facing.NORTH, 1, 2)
				.build();
	}

	static List<InjectionEngine.Entry> vanillaPool() {
		return List.of(
				new InjectionEngine.Entry("tpl_a", id("a"), null, 2, null),
				new InjectionEngine.Entry("tpl_b", id("b"), null, 3, null),
				new InjectionEngine.Entry("tpl_c", id("c"), null, 1, null),
				new InjectionEngine.Entry("empty", null, null, 10, null));
	}

	static InjectionEngine.Result run(List<InjectionEngine.Entry> existing, InjectionRegistry reg) {
		return InjectionEngine.apply(POOL, existing, reg.forPool(POOL), (spec, source) -> "bp:" + spec.blueprintId() + "<-" + source);
	}

	static List<String> shape(InjectionEngine.Result r) {
		return r.entries().stream().map(e -> (e.location() != null ? e.location().toString() : e.spec() != null ? e.spec().blueprintId().toString() : "-")
				+ "*" + e.weight()).toList();
	}

	static BlueprintRegistry blueprints(Blueprint... bps) {
		BlueprintRegistry r = new BlueprintRegistry();
		for (Blueprint b : bps) r.add(b);
		return r;
	}

	@Test
	void addsAppendAfterExistingElements() {
		Blueprint h = house("h1");
		InjectionRegistry reg = new InjectionRegistry();
		reg.add(new InjectionBuilder(id("mod_a")).into(TARGET).add(h, 4).plan(blueprints(h)));
		InjectionEngine.Result r = run(vanillaPool(), reg);
		assertEquals(List.of("test:a*2", "test:b*3", "test:c*1", "-*10", "test:h1*4"), shape(r));
		assertFalse(r.destructive());
		assertEquals(1, r.added().size());
		assertEquals("bp:test:h1<-test:mod_a", r.added().get(0).element());
	}

	@Test
	void orderDependsOnPriorityAndIdNotOnRegistrationOrder() {
		Blueprint h1 = house("o1"), h2 = house("o2"), h3 = house("o3");
		BlueprintRegistry bps = blueprints(h1, h2, h3);
		Function<Void, List<InjectionPlan>> plans = v -> List.of(
				new InjectionBuilder(id("zeta")).into(TARGET).add(h1, 1).plan(bps),
				new InjectionBuilder(id("alpha")).into(TARGET).add(h2, 1).plan(bps),
				new InjectionBuilder(id("late")).priority(10).into(TARGET).add(h3, 1).plan(bps));

		InjectionRegistry forward = new InjectionRegistry();
		plans.apply(null).forEach(forward::add);
		InjectionRegistry backward = new InjectionRegistry();
		List<InjectionPlan> rev = new ArrayList<>(plans.apply(null));
		java.util.Collections.reverse(rev);
		rev.forEach(backward::add);

		List<String> a = shape(run(vanillaPool(), forward)), b = shape(run(vanillaPool(), backward));
		assertEquals(a, b);
		assertEquals(List.of("test:o2*1", "test:o1*1", "test:o3*1"), a.subList(4, 7), "alpha < zeta at priority 0, then priority 10");
	}

	@Test
	void applyingTwiceChangesNothing() {
		Blueprint h = house("i1");
		InjectionRegistry reg = new InjectionRegistry();
		reg.add(new InjectionBuilder(id("mod_a")).into(TARGET).add(h, 4).plan(blueprints(h)));
		InjectionEngine.Result once = run(vanillaPool(), reg);
		InjectionEngine.Result twice = run(once.entries(), reg);
		assertEquals(shape(once), shape(twice));
		assertTrue(twice.added().isEmpty());
		assertTrue(twice.log().get(0).contains("already present"), twice.log().toString());
	}

	@Test
	void sameBlueprintFromTwoModsIsAddedOnce() {
		Blueprint h = house("d1");
		BlueprintRegistry bps = blueprints(h);
		InjectionRegistry reg = new InjectionRegistry();
		reg.add(new InjectionBuilder(id("mod_a")).into(TARGET).add(h, 4).plan(bps));
		reg.add(new InjectionBuilder(id("mod_b")).into(TARGET).add(h, 9).plan(bps));
		InjectionEngine.Result r = run(vanillaPool(), reg);
		assertEquals(1, r.entries().stream().filter(e -> e.spec() != null).count());
		assertEquals(4, r.added().get(0).weight(), "first in order (mod_a) wins");
		assertTrue(r.log().get(1).contains("added by test:mod_a"), r.log().toString());

		InjectionRegistry reg2 = new InjectionRegistry();
		reg2.add(new InjectionBuilder(id("mod_a")).into(TARGET).add(h, 4).plan(bps));
		reg2.add(new InjectionBuilder(id("mod_b")).into(TARGET).add(h, 4, o -> o.palette(Palettes.VILLAGE_DESERT)).plan(bps));
		assertEquals(2, run(vanillaPool(), reg2).added().size());
	}

	@Test
	void destructiveOpsRunFirstAndNeverTouchBlueprintElements() {
		Blueprint h = house("x1"), r = house("x2");
		BlueprintRegistry bps = blueprints(h, r);
		InjectionRegistry reg = new InjectionRegistry();
		reg.add(new InjectionBuilder(id("adder")).priority(-5).into(TARGET).add(h, 2).plan(bps));
		reg.add(new InjectionBuilder(id("remover")).into(TARGET)
				.removeTemplates(id("a"), id("nope"))
				.setTemplateWeight(id("c"), 7)
				.replaceTemplate(id("b"), r)
				.plan(bps));
		InjectionEngine.Result res = run(vanillaPool(), reg);
		assertTrue(res.destructive());
		assertEquals(List.of("test:x2*3", "test:c*7", "-*10", "test:x1*2"), shape(res), "replacement keeps position and weight");
		assertTrue(res.log().stream().anyMatch(l -> l.contains("test:nope - NO MATCH")), res.log().toString());

		InjectionEngine.Result again = run(res.entries(), reg);
		assertTrue(again.added().isEmpty());
		assertEquals(List.of("test:x2*3", "test:c*7", "-*10", "test:x1*2"), shape(again));
	}

	@Test
	void villageTargetsUseTheirPaletteAndVanillaIds() {
		Blueprint h = house("v1");
		InjectionPlan plan = new InjectionBuilder(id("v")).into(VillagePools.allHousesIncludingZombie())
				.add(h, 3, o -> o.villagerAt(2, 0, 2)).plan(blueprints(h));
		assertEquals(10, plan.adds().size());

		ElementSpec plains = plan.adds().get(Identifier.parse("minecraft:village/plains/houses")).get(0).spec();
		assertNull(plains.paletteId(), "plains palette is the blueprint default, stored as null");
		assertEquals(ProcessorChoice.INHERIT, plains.processors());
		assertEquals(Identifier.parse("minecraft:building_entrance"), plains.jigsaws().get(0).name());
		assertEquals(Facing.NORTH, plains.jigsaws().get(0).facing());
		assertEquals(JigsawSpec.EMPTY_POOL, plains.jigsaws().get(0).pool());

		JigsawSpec villager = plains.jigsaws().get(1);
		assertEquals(Facing.UP, villager.facing());
		assertEquals(Identifier.parse("minecraft:bottom"), villager.name());
		assertEquals(Identifier.parse("minecraft:village/plains/villagers"), villager.pool());
		assertTrue(villager.rollable());

		ElementSpec desert = plan.adds().get(Identifier.parse("minecraft:village/desert/houses")).get(0).spec();
		assertEquals(Palettes.VILLAGE_DESERT.id(), desert.paletteId());
		ElementSpec zombieTaiga = plan.adds().get(Identifier.parse("minecraft:village/taiga/zombie/houses")).get(0).spec();
		assertEquals(Palettes.VILLAGE_TAIGA.id(), zombieTaiga.paletteId());
		assertEquals(Identifier.parse("minecraft:village/taiga/zombie/villagers"), zombieTaiga.jigsaws().get(1).pool());
	}

	@Test
	void allowedPalettesLimitWhichVariantsGetTheBlueprint() {
		Blueprint sandy = Blueprint.builder(id("sandy"), 5, 4, 5).palette(Palettes.VILLAGE_DESERT).allowPalettes(Palettes.VILLAGE_DESERT)
				.fill(0, 0, 0, 4, 0, 4, Role.FLOOR).connector("door", ConnectorType.DOOR, 2, 1, 0, Facing.NORTH, 1, 2).build();
		InjectionPlan plan = new InjectionBuilder(id("s")).into(VillagePools.houses(VillageType.ALL)).add(sandy, 3).plan(blueprints(sandy));
		assertEquals(List.of(Identifier.parse("minecraft:village/desert/houses")), List.copyOf(plan.adds().keySet()));
		assertEquals(4, plan.notes().size());
		assertTrue(plan.notes().get(0).contains("does not allow"), plan.notes().toString());
	}

	@Test
	void invalidDefinitionsFailWithReadableMessages() {
		Blueprint h = house("e1");
		BlueprintRegistry ok = blueprints(h);

		assertMessage(() -> new InjectionBuilder(id("e")).into(TARGET).add(h, 1).plan(new BlueprintRegistry()), "test:e", "not registered");
		assertMessage(() -> new InjectionBuilder(id("e")).add(h, 1).plan(ok), "no target pools");
		assertMessage(() -> new InjectionBuilder(id("e")).into(TARGET).add(h, 0).plan(ok), "weight must be 1..150");
		assertMessage(() -> new InjectionBuilder(id("e")).into(TARGET).add(h, 1, o -> o.attach("window")).plan(ok), "'window'", "[door]");
		assertMessage(() -> new InjectionBuilder(id("e")).into(TARGET).add(h, 1, o -> o.attachAt(2, 1, 2, Facing.NORTH)).plan(ok), "not on the blueprint's north face");
		assertMessage(() -> new InjectionBuilder(id("e")).into(TARGET).add(h, 1, o -> o.villagerAt(9, 0, 0)).plan(ok), "outside blueprint");

		Blueprint bare = Blueprint.builder(id("bare"), 2, 2, 2).fill(0, 0, 0, 1, 0, 1, Role.FLOOR).build();
		assertMessage(() -> new InjectionBuilder(id("e")).into(TARGET).add(bare, 1).plan(blueprints(bare)), "declares none");
		assertMessage(() -> new InjectionBuilder(id("e")).into(TARGET).add(h, 1, o -> o.palette(Palettes.NETHER))
				.plan(blueprints(Blueprint.builder(id("strict"), 2, 2, 2).build())), "not registered");
	}

	@Test
	void frozenRegistryAndDuplicateIdsAreRejected() {
		Blueprint h = house("f1");
		BlueprintRegistry bps = blueprints(h);
		InjectionRegistry reg = new InjectionRegistry();
		reg.add(new InjectionBuilder(id("one")).into(TARGET).add(h, 1).plan(bps));
		assertMessage(() -> reg.add(new InjectionBuilder(id("one")).into(TARGET).add(h, 2).plan(bps)), "already registered");
		reg.freeze();
		assertMessage(() -> reg.add(new InjectionBuilder(id("two")).into(TARGET).add(h, 1).plan(bps)), "template pools were already loaded");
	}

	@Test
	void verifiedVanillaPoolIds() {
		assertEquals("minecraft:village/snowy/houses", VillagePools.housesPoolId(VillageType.SNOWY).toString());
		assertEquals("minecraft:village/savanna/zombie/houses", VillagePools.zombieHouses(VillageType.SAVANNA).pool().toString());
		assertEquals("minecraft:pillager_outpost/features", OutpostPools.features().pool().toString());
		assertEquals("minecraft:feature", OutpostPools.features().jigsawName().toString());
	}

	private static void assertMessage(org.junit.jupiter.api.function.Executable ex, String... parts) {
		InjectionException e = assertThrows(InjectionException.class, ex);
		for (String p : parts) assertTrue(e.getMessage().contains(p), "'" + p + "' missing in: " + e.getMessage());
	}
}
