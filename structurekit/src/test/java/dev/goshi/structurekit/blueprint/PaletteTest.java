package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaletteTest {
	@Test
	void fallbackChainAndInheritance() {
		Palette p = Palette.builder(TestBlueprints.id("p1")).put(Role.WALL, "minecraft:stone").put(Role.STAIR, "minecraft:stone_stairs").build();
		assertEquals("minecraft:stone", p.resolve(Role.FLOOR, 0).id());
		assertEquals("minecraft:stone_stairs", p.resolve(Role.ROOF_STAIR, 0).id());
		assertEquals("minecraft:stone", p.resolve(Role.BEAM, 0).id());
		Palette child = Palette.builder(TestBlueprints.id("p2")).parent(p).put(Role.WALL, "minecraft:bricks").build();
		assertEquals("minecraft:bricks", child.resolve(Role.WALL, 0).id());
		assertEquals("minecraft:stone_stairs", child.resolve(Role.STAIR, 0).id());
	}

	@Test
	void missingRoleErrorNamesPaletteAndRole() {
		Palette p = Palette.builder(TestBlueprints.id("p3")).put(Role.WALL, "minecraft:stone").build();
		BlueprintException e = assertThrows(BlueprintException.class, () -> p.resolve(Role.DOOR, 0));
		assertTrue(e.getMessage().contains("test:p3") && e.getMessage().contains("door"), e.getMessage());
		BlueprintException e2 = assertThrows(BlueprintException.class,
				() -> Blueprint.builder(TestBlueprints.id("nodoor"), 2, 3, 1).palette(p).door(0, 0, 0, Facing.NORTH).build());
		assertTrue(e2.getMessage().contains("door"), e2.getMessage());
	}

	@Test
	void builtInPalettesCoverEveryRoleTheDslUses() {
		for (Palette p : new Palette[]{Palettes.VILLAGE_PLAINS, Palettes.VILLAGE_DESERT, Palettes.VILLAGE_SAVANNA, Palettes.VILLAGE_SNOWY,
				Palettes.VILLAGE_TAIGA, Palettes.NETHER, Palettes.STONE, Palettes.RUIN}) {
			for (Role r : new Role[]{Role.WALL, Role.FLOOR, Role.ROOF, Role.ACCENT, Role.PILLAR, Role.BEAM, Role.STAIR, Role.SLAB, Role.ROOF_STAIR,
					Role.ROOF_SLAB, Role.GLASS, Role.GLASS_PANE, Role.DOOR, Role.TRAPDOOR, Role.FENCE, Role.FENCE_GATE, Role.LOW_WALL, Role.LIGHT,
					Role.FOUNDATION, Role.PATH, Role.SIGN, Role.WALL_SIGN}) {
				assertNotNull(p.resolve(r, 12345), p.id() + " / " + r);
			}
			assertSame(p, Palette.byId(p.id()));
		}
	}

	@Test
	void weightsAreRespected() {
		Palette p = Palette.builder(TestBlueprints.id("p4")).variant(Role.WALL, "minecraft:a", 9).variant(Role.WALL, "minecraft:b", 1).build();
		int a = 0, n = 10000;
		for (int i = 0; i < n; i++) if (p.resolve(Role.WALL, SkRandom.mix(i)).id().equals("minecraft:a")) a++;
		assertTrue(a > 8700 && a < 9300, "expected ~90% got " + a);
	}

	@Test
	void blockDefParsesAndRoundTrips() {
		BlockDef d = BlockDef.of("oak_stairs[half=top, facing=north]");
		assertEquals("minecraft:oak_stairs[facing=north,half=top]", d.toString());
		assertEquals(d, BlockDef.of(d.toString()));
		assertEquals(d.hashCode(), BlockDef.of(d.toString()).hashCode());
		assertTrue(BlockDef.of("cave_air").isAir());
		assertThrows(BlueprintException.class, () -> BlockDef.of("stone[oops]"));
		assertThrows(BlueprintException.class, () -> BlockDef.of("stone[a=b"));
	}
}
