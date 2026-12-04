package dev.goshi.structurekit.example;

import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.inject.VillageType;
import dev.goshi.structurekit.api.nbt.NbtBlueprints;
import dev.goshi.structurekit.example.blueprints.WishingWell;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class WishingWellTest {
	@Test
	void wellLoadsFromTheDocumentedPathAndFollowsVillagePalettes() throws Exception {
		String path = "/" + NbtBlueprints.resourcePath(WishingWell.ID);
		assertEquals("/data/structurekit_example/structurekit/wishing_well.nbt", path);
		Blueprint well;
		try (InputStream in = getClass().getResourceAsStream(path)) {
			assertNotNull(in, "missing " + path);
			well = WishingWell.finish(NbtBlueprints.builder(WishingWell.ID, in, WishingWell.OPTIONS));
		}
		assertEquals(5, well.sizeX());
		assertEquals(1, well.connectors(Rot.NONE, Mirror.NONE).size());
		BakedBlueprint plains = well.bake(1, VillageType.PLAINS.palette(), Rot.NONE, Mirror.NONE);
		BakedBlueprint desert = well.bake(1, VillageType.DESERT.palette(), Rot.NONE, Mirror.NONE);
		assertEquals("minecraft:oak_fence", plains.blockAt(0, 2, 0).id());
		assertNotEquals(plains.blockAt(0, 2, 0).id(), desert.blockAt(0, 2, 0).id(), "fences follow the palette");
		assertEquals("minecraft:water", plains.blockAt(2, 0, 2).id(), "unmapped blocks stay as saved");
		assertInstanceOf(BlockEntityData.Nbt.class, plains.blockEntityAt(0, 1, 2), "barrel contents are kept");
		assertEquals("true", plains.blockAt(2, 3, 2).get("hanging"));
		for (Rot r : Rot.values()) assertNotNull(well.bake(3, VillageType.SNOWY.palette(), r, Mirror.NONE));
	}
}
