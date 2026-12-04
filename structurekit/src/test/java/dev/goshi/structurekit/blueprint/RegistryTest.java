package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.*;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RegistryTest {
	private static Blueprint bp(String name, String... tags) {
		return Blueprint.builder(TestBlueprints.id(name), 2, 2, 2).tags(tags).fill(0, 0, 0, 1, 0, 1, Role.WALL).build();
	}

	@Test
	void lookupByIdAndDuplicateRejection() {
		BlueprintRegistry r = new BlueprintRegistry();
		Blueprint a = r.add(bp("a"));
		assertSame(a, r.find(TestBlueprints.id("a")).orElseThrow());
		assertTrue(r.find(TestBlueprints.id("zzz")).isEmpty());
		BlueprintException e = assertThrows(BlueprintException.class, () -> r.add(bp("a")));
		assertTrue(e.getMessage().contains("test:a"), e.getMessage());
	}

	@Test
	void tagsGroupAndAreSortedById() {
		BlueprintRegistry r = new BlueprintRegistry();
		r.add(bp("c", "houses", "village"));
		r.add(bp("a", "houses"));
		r.add(bp("b", "rooms"));
		assertEquals(List.of("test:a", "test:c"), r.withTag("houses").stream().map(b -> b.id().toString()).toList());
		assertEquals(List.of("test:b"), r.withTag("rooms").stream().map(b -> b.id().toString()).toList());
		assertEquals(List.of(), r.withTag("nope"));
		assertEquals(List.of("houses", "rooms", "village"), r.allTags());
		assertEquals(List.of("test:a", "test:b", "test:c"), r.idList());
	}

	@Test
	void freezeBlocksLateRegistrationWithAClearMessage() {
		BlueprintRegistry r = new BlueprintRegistry();
		r.add(bp("early"));
		r.freeze();
		assertTrue(r.isFrozen());
		BlueprintException e = assertThrows(BlueprintException.class, () -> r.add(bp("late")));
		assertTrue(e.getMessage().contains("frozen") && e.getMessage().contains("test:late"), e.getMessage());
		assertTrue(r.find(TestBlueprints.id("early")).isPresent(), "existing entries stay available");
	}

	@Test
	void tagsAreValidated() {
		for (String bad : new String[]{"Houses", "has space", "", "ü"}) {
			assertThrows(BlueprintException.class, () -> bp("t", bad), "tag '" + bad + "'");
		}
		assertEquals(java.util.Set.of("a:b/c", "x-y.z_1"), bp("ok", "a:b/c", "x-y.z_1").tags());
	}

	@Test
	void metadataExposesSizeConnectorsAndPaletteRestrictions() {
		Blueprint b = Blueprint.builder(TestBlueprints.id("meta"), 4, 3, 5).palette(Palettes.NETHER)
				.allowPalettes(Palettes.STONE)
				.connector("door", ConnectorType.DOOR, 0, 0, 0, Facing.NORTH).build();
		assertEquals(4, b.sizeX());
		assertEquals(1, b.connectors().size());
		assertTrue(b.allowsPalette(Palettes.STONE));
		assertTrue(b.allowsPalette(Palettes.NETHER), "the default palette is implicitly allowed");
		assertFalse(b.allowsPalette(Palettes.RUIN));
		assertTrue(bp("free").allowsPalette(Palettes.RUIN), "unrestricted allows everything");
	}
}
