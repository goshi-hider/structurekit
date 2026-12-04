package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PropertyTransformTest {
	private static BlockDef t(String spec, Rot r, Mirror m) {
		Blueprint bp = Blueprint.builder(TestBlueprints.id("p"), 1, 1, 1).set(0, 0, 0, BlockDef.of(spec)).build();
		return bp.bake(1, null, r, m).blockAt(0, 0, 0);
	}

	@Test
	void facingRotatesClockwiseAndMirrorsFirst() {
		assertEquals("test:thing[facing=east]", t("test:thing[facing=north]", Rot.CW_90, Mirror.NONE).toString());
		assertEquals("test:thing[facing=west]", t("test:thing[facing=north]", Rot.CCW_90, Mirror.NONE).toString());
		assertEquals("test:thing[facing=south]", t("test:thing[facing=north]", Rot.CW_180, Mirror.NONE).toString());
		assertEquals("test:thing[facing=south]", t("test:thing[facing=north]", Rot.NONE, Mirror.LEFT_RIGHT).toString());
		assertEquals("test:thing[facing=east]", t("test:thing[facing=east]", Rot.NONE, Mirror.LEFT_RIGHT).toString());
		assertEquals("test:thing[facing=west]", t("test:thing[facing=east]", Rot.NONE, Mirror.FRONT_BACK).toString());
		assertEquals("test:thing[facing=west]", t("test:thing[facing=north]", Rot.CW_90, Mirror.LEFT_RIGHT).toString());
		assertEquals("test:thing[facing=up]", t("test:thing[facing=up]", Rot.CW_90, Mirror.LEFT_RIGHT).toString());
	}

	@Test
	void doorsFlipHingeOnMirrorOnly() {
		assertEquals("minecraft:oak_door[facing=south,half=lower,hinge=right]",
				t("minecraft:oak_door[facing=north,half=lower,hinge=left]", Rot.NONE, Mirror.LEFT_RIGHT).toString());
		assertEquals("minecraft:oak_door[facing=east,half=lower,hinge=left]",
				t("minecraft:oak_door[facing=north,half=lower,hinge=left]", Rot.CW_90, Mirror.NONE).toString());
	}

	@Test
	void stairsSwapCornerHandednessOnMirror() {
		assertEquals("minecraft:oak_stairs[facing=south,shape=outer_left]",
				t("minecraft:oak_stairs[facing=north,shape=outer_right]", Rot.NONE, Mirror.LEFT_RIGHT).toString());
		assertEquals("minecraft:oak_stairs[facing=east,shape=outer_right]",
				t("minecraft:oak_stairs[facing=east,shape=outer_right]", Rot.NONE, Mirror.NONE).toString());
		assertEquals("minecraft:oak_stairs[facing=east,shape=inner_left]",
				t("minecraft:oak_stairs[facing=north,shape=inner_left]", Rot.CW_90, Mirror.NONE).toString());
		assertEquals("minecraft:oak_stairs[facing=east,shape=outer_right]",
				t("minecraft:oak_stairs[facing=east,shape=outer_left]", Rot.NONE, Mirror.LEFT_RIGHT).toString());
	}

	@Test
	void chestsAxisAndSidesAndRotation() {
		assertEquals("minecraft:chest[facing=south,type=right]", t("minecraft:chest[facing=north,type=left]", Rot.NONE, Mirror.LEFT_RIGHT).toString());
		assertEquals("minecraft:oak_slab[type=left]", t("minecraft:oak_slab[type=left]", Rot.NONE, Mirror.LEFT_RIGHT).toString(),
				"non-chest 'type' must be untouched");
		assertEquals("minecraft:oak_log[axis=z]", t("minecraft:oak_log[axis=x]", Rot.CW_90, Mirror.NONE).toString());
		assertEquals("minecraft:oak_log[axis=x]", t("minecraft:oak_log[axis=x]", Rot.CW_180, Mirror.NONE).toString());
		assertEquals("minecraft:oak_sign[rotation=4]", t("minecraft:oak_sign[rotation=0]", Rot.CW_90, Mirror.NONE).toString());
		assertEquals("minecraft:oak_sign[rotation=8]", t("minecraft:oak_sign[rotation=0]", Rot.NONE, Mirror.LEFT_RIGHT).toString());
		assertEquals("minecraft:oak_sign[rotation=12]", t("minecraft:oak_sign[rotation=4]", Rot.NONE, Mirror.FRONT_BACK).toString());
	}

	@Test
	void connectionSidesPermute() {
		assertEquals("minecraft:oak_fence[east=true,north=false,south=false,west=false]",
				t("minecraft:oak_fence[north=true,east=false,south=false,west=false]", Rot.CW_90, Mirror.NONE).toString());
		assertEquals("minecraft:oak_fence[east=false,north=false,south=true,west=false]",
				t("minecraft:oak_fence[north=true,east=false,south=false,west=false]", Rot.NONE, Mirror.LEFT_RIGHT).toString());
		assertEquals("minecraft:cobblestone_wall[east=none,north=none,south=none,west=low]",
				t("minecraft:cobblestone_wall[north=none,east=low,south=none,west=none]", Rot.NONE, Mirror.FRONT_BACK).toString());
	}

	@Test
	void railsAndOrientation() {
		assertEquals("minecraft:rail[shape=east_west]", t("minecraft:rail[shape=north_south]", Rot.CW_90, Mirror.NONE).toString());
		assertEquals("minecraft:rail[shape=ascending_east]", t("minecraft:rail[shape=ascending_north]", Rot.CW_90, Mirror.NONE).toString());
		assertEquals("minecraft:rail[shape=south_west]", t("minecraft:rail[shape=south_east]", Rot.NONE, Mirror.FRONT_BACK).toString());
		assertEquals("minecraft:rail[shape=south_east]", t("minecraft:rail[shape=north_east]", Rot.CW_90, Mirror.NONE).toString());
		assertEquals("minecraft:jigsaw[orientation=east_up]", t("minecraft:jigsaw[orientation=north_up]", Rot.CW_90, Mirror.NONE).toString());
	}

	@Test
	void rotatingThenInverseRotatingRestoresEverything() {
		String[] specs = {"minecraft:oak_stairs[facing=north,half=top,shape=inner_right]", "minecraft:oak_door[facing=west,half=upper,hinge=right]",
				"minecraft:oak_wall_sign[facing=south]", "minecraft:oak_sign[rotation=5]", "minecraft:oak_fence[east=true,north=false,south=true,west=false]",
				"minecraft:rail[shape=north_west]", "minecraft:chest[facing=east,type=left]", "minecraft:oak_log[axis=x]"};
		for (String s : specs) for (Rot r : Rot.values()) {
			BlockDef rotated = t(s, r, Mirror.NONE);
			assertEquals(BlockDef.of(s), t(rotated.toString(), r.inverse(), Mirror.NONE), s + " via " + r);
		}
		for (String s : specs) for (Mirror m : new Mirror[]{Mirror.LEFT_RIGHT, Mirror.FRONT_BACK}) {
			assertEquals(BlockDef.of(s), t(t(s, Rot.NONE, m).toString(), Rot.NONE, m), s + " mirrored twice " + m);
		}
	}
}
