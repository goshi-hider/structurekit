package dev.goshi.structurekit.api.processor;

import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintPlacer;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.blueprint.MapWorld;
import dev.goshi.structurekit.internal.processor.ProcessorWorld;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class ProcessorTest {
	static Identifier id(String p) { return Identifier.fromNamespaceAndPath("test", p); }

	static final Blueprint HALL = Blueprint.builder(id("hall"), 20, 8, 20).palette(Palettes.STONE)
			.fill(0, 0, 0, 19, 0, 19, BlockDef.of("minecraft:cobblestone"))
			.walls(0, 1, 0, 19, 6, 19, Role.WALL)
			.stairRun(2, 1, 2, Facing.SOUTH, 5, Role.STAIR)
			.chest(5, 1, 5, Facing.NORTH, LootTables.SIMPLE_DUNGEON)
			.set(8, 1, 8, BlockDef.of("minecraft:chest", "facing", "north"))
			.set(9, 1, 8, BlockDef.of("minecraft:barrel", "facing", "up"))
			.door(10, 1, 0, Facing.NORTH)
			.build();

	static final int OX = 3, OY = 70, OZ = -7;

	static MapWorld place(List<BlockProcessor> processors, Box clip) {
		MapWorld w = new MapWorld();
		place(w, processors, clip);
		return w;
	}

	static void place(MapWorld w, List<BlockProcessor> processors, Box clip) {
		BakedBlueprint baked = HALL.bake(99);
		BlueprintPlacer.place(ProcessorWorld.wrap(w, processors, HALL.id(), baked.seed(), OX, OY, OZ), baked, OX, OY, OZ, clip);
	}

	static List<BlockProcessor> all() {
		return List.of(Processors.mossify(0.3), Processors.crack(0.2), Processors.decay(0.25),
				Processors.weighted("minecraft:smooth_stone", Map.of("minecraft:smooth_stone", 3, "minecraft:andesite", 1)),
				Processors.lootFiller(LootTables.of("test:chests/filler")));
	}

	static long count(MapWorld w, String prefix) {
		return w.blocks.values().stream().filter(v -> v.startsWith(prefix)).count();
	}

	@Test
	void chunkByChunkInAnyOrderEqualsOnePass() {
		MapWorld whole = place(all(), Box.unbounded());
		List<Box> chunks = new ArrayList<>();
		for (int cx = Math.floorDiv(OX, 16); cx <= Math.floorDiv(OX + 19, 16); cx++) {
			for (int cz = Math.floorDiv(OZ, 16); cz <= Math.floorDiv(OZ + 19, 16); cz++) {
				chunks.add(new Box(cx * 16, 0, cz * 16, cx * 16 + 15, 127, cz * 16 + 15));
			}
		}
		for (long shuffle = 0; shuffle < 5; shuffle++) {
			List<Box> order = new ArrayList<>(chunks);
			Collections.shuffle(order, new Random(shuffle));
			MapWorld pieces = new MapWorld();
			for (Box b : order) place(pieces, all(), b);
			assertEquals(whole.blocks, pieces.blocks);
			assertEquals(whole.blockEntities, pieces.blockEntities);
		}
		assertEquals(whole.blocks, place(all(), Box.unbounded()).blocks, "same seed, same result");
	}

	@Test
	void builtInsDoWhatTheySay() {
		MapWorld plain = place(List.of(), Box.unbounded());
		MapWorld moss = place(List.of(Processors.mossify(0.5)), Box.unbounded());
		long cobble = count(plain, "minecraft:cobblestone"), mossy = count(moss, "minecraft:mossy_cobblestone");
		assertTrue(mossy > cobble * 0.35 && mossy < cobble * 0.65, mossy + " of " + cobble);
		assertTrue(moss.blocks.values().stream().anyMatch(v -> v.startsWith("minecraft:mossy_stone_brick_stairs[")),
				"stairs swap to mossy stairs and keep their properties");
		assertEquals(count(plain, "minecraft:stone_brick_stairs[facing=south"), count(moss, "minecraft:stone_brick_stairs[facing=south")
				+ count(moss, "minecraft:mossy_stone_brick_stairs[facing=south"));

		MapWorld decayed = place(List.of(Processors.decay(1.0)), Box.unbounded());
		assertEquals(400, count(decayed, "minecraft:cobblestone"), "the bottom layer is never decayed");
		assertEquals(0, count(decayed, "minecraft:stone_bricks"), "walls above the floor are left out at chance 1");
		assertTrue(count(decayed, "minecraft:chest") >= 2 && count(decayed, "minecraft:barrel") == 1, "containers stay");
		assertTrue(count(decayed, "minecraft:iron_door") == 2, "both door halves stay");
		assertEquals(plain.blockEntities.keySet(), decayed.blockEntities.keySet());

		MapWorld filled = place(List.of(Processors.lootFiller(LootTables.of("test:chests/filler"))), Box.unbounded());
		assertEquals("minecraft:chests/simple_dungeon", ((BlockEntityData.Loot) filled.blockEntities.get((OX + 5) + "," + (OY + 1) + "," + (OZ + 5))).lootTable(),
				"a container with its own table keeps it");
		assertEquals("test:chests/filler", ((BlockEntityData.Loot) filled.blockEntities.get((OX + 8) + "," + (OY + 1) + "," + (OZ + 8))).lootTable());
		assertEquals("test:chests/filler", ((BlockEntityData.Loot) filled.blockEntities.get((OX + 9) + "," + (OY + 1) + "," + (OZ + 8))).lootTable());
		assertNotNull(((BlockEntityData.Loot) filled.blockEntities.get((OX + 8) + "," + (OY + 1) + "," + (OZ + 8))).seed(), "filled containers get a seed");
	}

	@Test
	void weightedIgnoresMapOrder() {
		Map<String, Integer> a = new LinkedHashMap<>(), b = new LinkedHashMap<>();
		a.put("minecraft:cobblestone", 2); a.put("minecraft:andesite", 1); a.put("minecraft:tuff", 1);
		b.put("minecraft:tuff", 1); b.put("minecraft:andesite", 1); b.put("minecraft:cobblestone", 2);
		MapWorld wa = place(List.of(Processors.weighted("cobblestone", a)), Box.unbounded());
		MapWorld wb = place(List.of(Processors.weighted("cobblestone", b)), Box.unbounded());
		assertEquals(wa.blocks, wb.blocks);
		assertTrue(count(wa, "minecraft:andesite") > 50 && count(wa, "minecraft:tuff") > 50);
		assertThrows(IllegalArgumentException.class, () -> Processors.weighted("x", Map.of("y", 0)));
		assertThrows(IllegalArgumentException.class, () -> Processors.swap("a", "b", 1.5));
	}

	@Test
	void customAndBrokenProcessors() {
		BlockProcessor everythingGold = (ctx, block) -> block.isAir() ? block : block.withId("minecraft:gold_block").without("facing");
		BlockProcessor boom = Processors.named("boom", (ctx, block) -> { throw new IllegalStateException("bug"); });
		MapWorld w = place(List.of(boom, everythingGold), Box.unbounded());
		assertTrue(count(w, "minecraft:gold_block") > 400, "a throwing processor is skipped, the rest still run");
		BlockProcessor localY = (ctx, block) -> ctx.localY() == 0 && !block.isAir() ? BlockDef.of("minecraft:dirt") : block;
		assertEquals(400, count(place(List.of(localY), Box.unbounded()), "minecraft:dirt"), "local coordinates are relative to the piece origin");
	}

	@Test
	void namedProcessorsResolveLazily() {
		Identifier rid = Identifier.fromNamespaceAndPath("test", "to_dirt_" + System.nanoTime());
		BlockProcessor ref = Processors.ref(rid);
		MapWorld before = place(List.of(ref), Box.unbounded());
		assertEquals(place(List.of(), Box.unbounded()).blocks, before.blocks, "unregistered refs do nothing");
		Processors.register(rid, Processors.swap("cobblestone", "dirt", 1.0));
		assertEquals(400, count(place(List.of(ref), Box.unbounded()), "minecraft:dirt"));
		assertThrows(IllegalStateException.class, () -> Processors.register(rid, Processors.mossify(1)));
	}
}
