package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Feature;
import dev.goshi.structurekit.api.blueprint.Features;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.blueprint.Mirror;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FeatureTest {
	static final Feature POST = (c, x, y, z, f) -> {
		for (int i = 0; i < 3; i++) c.set(x, y + i, z, BlockDef.of("minecraft:oak_log"));
		c.set(x + f.dx(), y + 2, z + f.dz(), BlockDef.of("minecraft:lantern"));
	};

	@Test
	void featuresByInstanceAndById() {
		Identifier fid = Identifier.fromNamespaceAndPath("test", "post_" + System.nanoTime());
		BlueprintException e = assertThrows(BlueprintException.class,
				() -> Blueprint.builder(TestBlueprints.id("posts_by_id"), 5, 4, 5).feature(fid, 2, 0, 2, Facing.EAST).build());
		assertTrue(e.getMessage().contains("feature " + fid + " is not registered"), e.getMessage());
		Features.register(fid, POST);
		Blueprint direct = Blueprint.builder(TestBlueprints.id("posts"), 5, 4, 5).feature(POST, 2, 0, 2, Facing.EAST).build();
		Blueprint byId2 = Blueprint.builder(TestBlueprints.id("posts_by_id2"), 5, 4, 5).feature(fid, 2, 0, 2, Facing.EAST).build();
		for (Rot r : Rot.values()) {
			assertEquals(direct.bake(1, null, r, Mirror.NONE).writtenCells(), byId2.bake(1, null, r, Mirror.NONE).writtenCells());
		}
		assertEquals("minecraft:lantern", direct.bake(1).blockAt(3, 2, 2).id());
		assertThrows(IllegalStateException.class, () -> Features.register(fid, POST));
	}
}
