package dev.goshi.structurekit.api.nbt;

import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.api.blueprint.EntitySpec;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Palettes;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.api.blueprint.Rot;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class NbtBlueprintTest {
	private static Identifier id(String p) { return Identifier.fromNamespaceAndPath("test", p); }

	@Test
	void readsVanillaVillageHouse() throws IOException {
		try (InputStream in = getClass().getResourceAsStream("/data/minecraft/structure/village/plains/houses/plains_small_house_1.nbt")) {
			assertNotNull(in, "vanilla template not on the test classpath");
			Blueprint bp = NbtBlueprints.builder(id("vanilla_house"), in, NbtOptions.DEFAULT).build();
			int written = 0;
			for (Rot r : Rot.values()) {
				BakedBlueprint b = bp.bake(7, Palettes.VILLAGE_PLAINS, r, Mirror.NONE);
				int n = 0;
				for (int x = 0; x < b.sizeX(); x++)
					for (int y = 0; y < b.sizeY(); y++)
						for (int z = 0; z < b.sizeZ(); z++) {
							BlockDef d = b.blockAt(x, y, z);
							if (d == null) continue;
							n++;
							assertNotEquals("minecraft:jigsaw", d.id(), "jigsaw blocks must become their final state");
						}
				if (written == 0) written = n;
				assertEquals(written, n, "rotation must not change the block count");
			}
			assertTrue(written > 50, "expected a house, got " + written + " blocks");
			assertTrue(bp.sizeX() > 3 && bp.sizeY() > 3 && bp.sizeZ() > 3);
		}
	}

	private static byte[] template(boolean twoPalettes) throws Exception {
		CompoundTag root = new CompoundTag();
		root.put("size", ints(3, 2, 3));
		ListTag pal = new ListTag();
		pal.add(state("minecraft:oak_stairs", "facing", "north", "half", "bottom"));
		pal.add(state("minecraft:chest", "facing", "south"));
		pal.add(state("minecraft:jigsaw", "orientation", "north_up"));
		pal.add(state("minecraft:air"));
		pal.add(state("minecraft:oak_planks"));
		if (twoPalettes) {
			ListTag pal2 = pal.copy();
			pal2.set(4, state("minecraft:spruce_planks"));
			ListTag both = new ListTag();
			both.add(pal);
			both.add(pal2);
			root.put("palettes", both);
		} else {
			root.put("palette", pal);
		}
		ListTag blocks = new ListTag();
		blocks.add(block(1, 0, 0, 0, null));
		blocks.add(block(0, 0, 0, 1, TagParser.parseCompoundFully("{id:\"minecraft:chest\",Items:[{Slot:0b,id:\"minecraft:apple\",count:3}]}")));
		blocks.add(block(2, 0, 2, 2, TagParser.parseCompoundFully("{final_state:\"minecraft:oak_planks\",name:\"minecraft:bottom\"}")));
		blocks.add(block(1, 1, 1, 3, null));
		blocks.add(block(0, 1, 2, 4, null));
		root.put("blocks", blocks);
		ListTag ents = new ListTag();
		CompoundTag e = new CompoundTag();
		ListTag pos = new ListTag();
		pos.add(DoubleTag.valueOf(0.5));
		pos.add(DoubleTag.valueOf(1.5));
		pos.add(DoubleTag.valueOf(0.03));
		e.put("pos", pos);
		e.put("blockPos", ints(0, 1, 0));
		CompoundTag data = TagParser.parseCompoundFully("{id:\"minecraft:item_frame\",Facing:3b}");
		ListTag rot = new ListTag();
		rot.add(FloatTag.valueOf(0f));
		rot.add(FloatTag.valueOf(0f));
		data.put("Rotation", rot);
		e.put("nbt", data);
		ents.add(e);
		root.put("entities", ents);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		NbtIo.writeCompressed(root, out);
		return out.toByteArray();
	}

	private static ListTag ints(int... v) {
		ListTag l = new ListTag();
		for (int i : v) l.add(IntTag.valueOf(i));
		return l;
	}

	private static CompoundTag state(String id, String... props) {
		CompoundTag c = new CompoundTag();
		c.putString("id", id);
		if (props.length > 0) {
			CompoundTag p = new CompoundTag();
			for (int i = 0; i < props.length; i += 2) p.putString(props[i], props[i + 1]);
			c.put("properties", p);
		}
		return c;
	}

	private static CompoundTag block(int x, int y, int z, int state, CompoundTag nbt) {
		CompoundTag b = new CompoundTag();
		b.put("pos", ints(x, y, z));
		b.putInt("state", state);
		if (nbt != null) b.put("nbt", nbt);
		return b;
	}

	private static Blueprint load(String name, NbtOptions o, boolean twoPalettes) throws Exception {
		return NbtBlueprints.builder(id(name), new ByteArrayInputStream(template(twoPalettes)), o).build();
	}

	@Test
	void importsBlocksBlockEntitiesJigsawsAndEntities() throws Exception {
		BakedBlueprint b = load("basic", NbtOptions.DEFAULT, false).bake(1, Palettes.STONE, Rot.NONE, Mirror.NONE);
		assertEquals("minecraft:oak_stairs", b.blockAt(1, 0, 0).id());
		assertEquals("north", b.blockAt(1, 0, 0).get("facing"));
		assertEquals("minecraft:oak_planks", b.blockAt(2, 0, 2).id(), "jigsaw becomes its final_state");
		assertTrue(b.blockAt(1, 1, 1).isAir(), "air is written by default");
		assertNull(b.blockAt(2, 1, 2), "cells not in the template stay untouched");

		BlockEntityData be = b.blockEntityAt(0, 0, 0);
		BlockEntityData.Nbt nbt = assertInstanceOf(BlockEntityData.Nbt.class, be);
		CompoundTag parsed = TagParser.parseCompoundFully(nbt.snbt());
		assertEquals("minecraft:apple", parsed.getListOrEmpty("Items").getCompoundOrEmpty(0).getStringOr("id", ""), "SNBT must round-trip");
		assertNull(b.blockEntityAt(2, 0, 2), "jigsaw data is dropped");

		assertEquals(1, b.entities().size());
		EntitySpec e = b.entities().get(0);
		assertEquals("minecraft:item_frame", e.typeId());
		assertNotNull(e.nbt());
		assertEquals(3, TagParser.parseCompoundFully(e.nbt().snbt()).getByteOr("Facing", (byte) 0));
	}

	@Test
	void rotationTurnsBlocksAndEntityBlockPositions() throws Exception {
		Blueprint bp = load("rot", NbtOptions.DEFAULT, false);
		BakedBlueprint b = bp.bake(1, Palettes.STONE, Rot.CW_90, Mirror.NONE);
		int[] c = Blueprint.transformCell(3, 3, 1, 0, 0, Rot.CW_90, Mirror.NONE);
		assertEquals("minecraft:oak_stairs", b.blockAt(c[0], c[1], c[2]).id());
		assertEquals("east", b.blockAt(c[0], c[1], c[2]).get("facing"), "north turns east under CW_90");
		int[] fb = Blueprint.transformCell(3, 3, 0, 1, 0, Rot.CW_90, Mirror.NONE);
		EntitySpec e = b.entities().get(0);
		assertEquals(fb[0], e.nbt().blockX());
		assertEquals(fb[1], e.nbt().blockY());
		assertEquals(fb[2], e.nbt().blockZ());
		assertEquals(fb[0], (int) Math.floor(e.x()), "entity position and block position turn together");
		assertEquals(fb[2], (int) Math.floor(e.z()));
	}

	@Test
	void optionsIgnoreAirDropDataAndMapRoles() throws Exception {
		NbtOptions o = NbtOptions.DEFAULT.ignoreAir().withoutBlockEntities().withoutEntities()
				.role("minecraft:oak_stairs", Role.STAIR).role("oak_planks", Role.WALL);
		BakedBlueprint b = load("opts", o, false).bake(1, Palettes.VILLAGE_DESERT, Rot.NONE, Mirror.NONE);
		assertNull(b.blockAt(1, 1, 1), "ignoreAir leaves the cell untouched");
		assertNull(b.blockEntityAt(0, 0, 0));
		assertTrue(b.entities().isEmpty());
		BlockDef stair = b.blockAt(1, 0, 0);
		assertEquals("minecraft:sandstone_stairs", stair.id(), "role follows the palette");
		assertEquals("north", stair.get("facing"), "template properties are kept");
		assertEquals("minecraft:sandstone", b.blockAt(0, 1, 2).id());
		assertEquals("minecraft:sandstone", b.blockAt(2, 0, 2).id(), "a jigsaw's final state is mapped too");
	}

	@Test
	void multiplePalettesPickPerSeedOrFixed() throws Exception {
		Blueprint bp = load("pals", NbtOptions.DEFAULT, true);
		boolean oak = false, spruce = false;
		for (long seed = 0; seed < 64 && !(oak && spruce); seed++) {
			String idAt = bp.bake(seed, Palettes.STONE, Rot.NONE, Mirror.NONE).blockAt(0, 1, 2).id();
			oak |= idAt.equals("minecraft:oak_planks");
			spruce |= idAt.equals("minecraft:spruce_planks");
			assertEquals(idAt, bp.bake(seed, Palettes.STONE, Rot.NONE, Mirror.NONE).blockAt(0, 1, 2).id(), "same seed, same palette");
		}
		assertTrue(oak && spruce, "both palettes appear over seeds");
		Blueprint fixed = load("pals_fixed", NbtOptions.DEFAULT.palette(1), true);
		for (long seed = 0; seed < 16; seed++) {
			assertEquals("minecraft:spruce_planks", fixed.bake(seed, Palettes.STONE, Rot.NONE, Mirror.NONE).blockAt(0, 1, 2).id());
		}
		assertThrows(BlueprintException.class, () -> load("pals_bad", NbtOptions.DEFAULT.palette(2), true));
	}

	@Test
	void builderAcceptsExtraStepsAfterTheTemplate() throws Exception {
		Blueprint bp = NbtBlueprints.builder(id("extra"), new ByteArrayInputStream(template(false)), NbtOptions.DEFAULT)
				.set(1, 1, 1, BlockDef.of("minecraft:lantern"))
				.tags("nbt_test")
				.build();
		assertEquals("minecraft:lantern", bp.bake(1, Palettes.STONE, Rot.NONE, Mirror.NONE).blockAt(1, 1, 1).id());
		assertTrue(bp.tags().contains("nbt_test"));
	}

	@Test
	void rejectsFilesThatAreNotTemplates() throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		NbtIo.writeCompressed(new CompoundTag(), out);
		assertThrows(BlueprintException.class, () -> NbtBlueprints.builder(id("empty"), new ByteArrayInputStream(out.toByteArray()), NbtOptions.DEFAULT));
		assertThrows(BlueprintException.class, () -> NbtBlueprints.builder(id("garbage"), new ByteArrayInputStream(new byte[]{1, 2, 3}), NbtOptions.DEFAULT));
	}
}
