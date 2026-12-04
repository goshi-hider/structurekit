package dev.goshi.structurekit.api.condition;

import dev.goshi.structurekit.api.inject.VillageType;
import dev.goshi.structurekit.internal.condition.Facts;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static dev.goshi.structurekit.api.condition.Conditions.Result.FALSE;
import static dev.goshi.structurekit.api.condition.Conditions.Result.TRUE;
import static dev.goshi.structurekit.api.condition.Conditions.Result.UNKNOWN;
import static org.junit.jupiter.api.Assertions.*;

class ConditionTest {
	static final Identifier PLAINS = Identifier.withDefaultNamespace("plains");
	static final Identifier DESERT = Identifier.withDefaultNamespace("desert");
	static final Identifier IS_FOREST = Identifier.withDefaultNamespace("is_forest");

	static Facts poolLoad(String pool) {
		return new Facts(ConditionPhase.POOL_LOAD).pool(Identifier.withDefaultNamespace(pool)).mods(Set.of("fabric-api")::contains);
	}

	static Facts world(Identifier biome, int x, int y, int z) {
		return new Facts(ConditionPhase.PIECE_PLACEMENT).biome(() -> biome, t -> t.equals(IS_FOREST) && biome.getPath().contains("forest"))
				.dimension(Conditions.OVERWORLD).pos(x, y, z).seed(x * 31L + z).difficulty(() -> Difficulty.NORMAL);
	}

	@Test
	void factsMissingInAPhaseAreUnknownNotFalse() {
		Facts pool = poolLoad("village/plains/houses");
		assertEquals(UNKNOWN, Conditions.evaluate(Conditions.biome(PLAINS), pool));
		assertEquals(UNKNOWN, Conditions.evaluate(Conditions.dimension(Conditions.THE_NETHER), pool));
		assertEquals(UNKNOWN, Conditions.evaluate(Conditions.not(Conditions.biome(PLAINS)), pool));
		assertEquals(UNKNOWN, Conditions.evaluate(ctx -> ctx.y() > 3, pool), "custom lambdas reading a missing fact are UNKNOWN too");
		assertEquals(TRUE, Conditions.evaluate(Conditions.modLoaded("fabric-api"), pool));
		assertEquals(FALSE, Conditions.evaluate(Conditions.modLoaded("nope"), pool));
	}

	@Test
	void threeValuedCombinatorsDecideAsEarlyAsPossible() {
		Facts pool = poolLoad("village/plains/houses");
		Condition biome = Conditions.biome(PLAINS);
		assertEquals(FALSE, Conditions.evaluate(Conditions.allOf(biome, Conditions.never()), pool));
		assertEquals(UNKNOWN, Conditions.evaluate(Conditions.allOf(biome, Conditions.always()), pool));
		assertEquals(TRUE, Conditions.evaluate(Conditions.anyOf(biome, Conditions.always()), pool));
		assertEquals(UNKNOWN, Conditions.evaluate(Conditions.anyOf(biome, Conditions.never()), pool));
		assertEquals(TRUE, Conditions.evaluate(Conditions.allOf(), pool));
		assertEquals(FALSE, Conditions.evaluate(Conditions.anyOf(), pool));
		assertEquals(UNKNOWN, Conditions.evaluate(Conditions.named("x", Conditions.allOf(biome, Conditions.always())), pool));
		Condition nested = ctx -> Conditions.allOf(biome).test(ctx) && true;
		assertEquals(UNKNOWN, Conditions.evaluate(nested, pool));
	}

	@Test
	void worldFacts() {
		assertEquals(TRUE, Conditions.evaluate(Conditions.biome(PLAINS, DESERT), world(PLAINS, 0, 64, 0)));
		assertEquals(FALSE, Conditions.evaluate(Conditions.biome(DESERT), world(PLAINS, 0, 64, 0)));
		assertEquals(TRUE, Conditions.evaluate(Conditions.biomeTag(IS_FOREST), world(Identifier.withDefaultNamespace("dark_forest"), 0, 64, 0)));
		assertEquals(TRUE, Conditions.evaluate(Conditions.dimension(Conditions.OVERWORLD), world(PLAINS, 0, 64, 0)));
		assertEquals(TRUE, Conditions.evaluate(Conditions.difficultyAtLeast(Difficulty.EASY), world(PLAINS, 0, 64, 0)));
		assertEquals(FALSE, Conditions.evaluate(Conditions.difficulty(Difficulty.HARD), world(PLAINS, 0, 64, 0)));
		assertEquals(TRUE, Conditions.evaluate(Conditions.yBetween(60, 70), world(PLAINS, 0, 64, 0)));
		assertEquals(TRUE, Conditions.evaluate(Conditions.not(Conditions.biome(DESERT)), world(PLAINS, 0, 64, 0)));
	}

	@Test
	void villageVariantIsDecidedAtPoolLoad() {
		Condition snowyOrTaiga = Conditions.villageVariant(VillageType.SNOWY, VillageType.TAIGA);
		assertEquals(TRUE, Conditions.evaluate(snowyOrTaiga, poolLoad("village/snowy/houses")));
		assertEquals(TRUE, Conditions.evaluate(snowyOrTaiga, poolLoad("village/taiga/zombie/houses")));
		assertEquals(FALSE, Conditions.evaluate(snowyOrTaiga, poolLoad("village/plains/houses")));
		assertEquals(FALSE, Conditions.evaluate(snowyOrTaiga, poolLoad("pillager_outpost/features")), "non-village pools are false, not unknown");
		assertEquals(FALSE, Conditions.evaluate(snowyOrTaiga, new Facts(ConditionPhase.STRUCTURE_START)), "new structures have no village");
		assertEquals(VillageType.DESERT, VillageType.fromPool(Identifier.withDefaultNamespace("village/desert/zombie/houses")));
		assertNull(VillageType.fromPool(Identifier.withDefaultNamespace("bastion/units")));
	}

	@Test
	void chanceIsDeterministicPerSiteAndRoughlyRight() {
		Condition c = Conditions.chance(0.3);
		int yes = 0;
		for (int i = 0; i < 4000; i++) {
			Conditions.Result a = Conditions.evaluate(c, world(PLAINS, i, 64, i * 7));
			assertEquals(a, Conditions.evaluate(c, world(PLAINS, i, 64, i * 7)), "same site, same answer");
			if (a == TRUE) yes++;
		}
		assertTrue(yes > 1000 && yes < 1400, "about 30% expected, got " + yes);
		assertThrows(IllegalArgumentException.class, () -> Conditions.chance(1.5));
	}

	@Test
	void throwingConditionsFailClosed() {
		Condition boom = Conditions.named("boom", ctx -> { throw new IllegalStateException("bug"); });
		assertEquals(FALSE, Conditions.evaluate(boom, world(PLAINS, 0, 0, 0)));
	}

	@Test
	void namedConditionsResolveLazily() {
		Identifier id = Identifier.fromNamespaceAndPath("test", "always_plains_" + System.nanoTime());
		Condition ref = Conditions.ref(id);
		assertEquals(FALSE, Conditions.evaluate(ref, world(PLAINS, 0, 0, 0)), "unregistered refs are false");
		Conditions.register(id, Conditions.biome(PLAINS));
		assertEquals(TRUE, Conditions.evaluate(ref, world(PLAINS, 0, 0, 0)));
		assertEquals(UNKNOWN, Conditions.evaluate(ref, poolLoad("x")));
		assertThrows(IllegalStateException.class, () -> Conditions.register(id, Conditions.always()));
	}

	@Test
	void factoriesRejectBadInput() {
		assertThrows(IllegalArgumentException.class, Conditions::biome);
		assertThrows(IllegalArgumentException.class, () -> Conditions.allOf((Condition) null));
		assertThrows(IllegalArgumentException.class, () -> Conditions.yBetween(5, 1));
		assertTrue(Conditions.allOf(Conditions.biome(PLAINS), Conditions.chance(0.5)).describe().contains("chance 0.5"));
	}
}
