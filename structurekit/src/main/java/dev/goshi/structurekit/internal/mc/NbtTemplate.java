package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.internal.SkLog;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

public record NbtTemplate(int sizeX, int sizeY, int sizeZ, List<List<BlockDef>> palettes, List<Block> blocks, List<Entity> entities,
						  int dataVersion) {
	private static final String JIGSAW = "minecraft:jigsaw";

	public record Block(int x, int y, int z, int state, String nbt, BlockDef fixed) {}

	public record Entity(double x, double y, double z, int blockX, int blockY, int blockZ, String typeId, float yaw, String snbt) {}

	public static NbtTemplate read(InputStream in, String source) {
		CompoundTag tag;
		try {
			tag = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
		} catch (IOException e) {
			throw new BlueprintException("Could not read structure template " + source + ": " + e.getMessage(), e);
		}
		return parse(upgrade(tag, source), source);
	}

	static CompoundTag upgrade(CompoundTag tag, String source) {
		int version = NbtUtils.getDataVersion(tag, 500);
		int current;
		try {
			current = NbtUtils.addCurrentDataVersion(new CompoundTag()).getIntOr("DataVersion", version);
		} catch (Throwable t) {
			return tag;
		}
		if (version >= current) return tag;
		try {
			SkLog.info("Upgrading structure template {} from data version {} to {}", source, version, current);
			return DataFixTypes.STRUCTURE.updateToCurrentVersion(DataFixers.getDataFixer(), tag, version);
		} catch (Throwable t) {
			SkLog.warn("Could not upgrade structure template {} (data version {}): {}; using it as is", source, version, t.toString());
			return tag;
		}
	}

	public static NbtTemplate parse(CompoundTag tag, String source) {
		ListTag size = tag.getListOrEmpty("size");
		if (size.size() != 3) throw new BlueprintException("Structure template " + source + " has no valid 'size'; is it a structure block file?");
		int sx = size.getIntOr(0, 0), sy = size.getIntOr(1, 0), sz = size.getIntOr(2, 0);

		List<List<BlockDef>> palettes = new ArrayList<>();
		ListTag many = tag.getListOrEmpty("palettes");
		if (!many.isEmpty()) {
			for (int i = 0; i < many.size(); i++) palettes.add(palette(many.getListOrEmpty(i), source));
		} else {
			palettes.add(palette(tag.getListOrEmpty("palette"), source));
		}

		List<Block> blocks = new ArrayList<>();
		ListTag list = tag.getListOrEmpty("blocks");
		for (int i = 0; i < list.size(); i++) {
			CompoundTag b = list.getCompoundOrEmpty(i);
			ListTag pos = b.getListOrEmpty("pos");
			int x = pos.getIntOr(0, -1), y = pos.getIntOr(1, -1), z = pos.getIntOr(2, -1);
			if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz) {
				SkLog.warnOnce("nbtpos:" + source, "Structure template {} has a block outside its size at {},{},{}; skipping such blocks", source, x, y, z);
				continue;
			}
			int state = b.getIntOr("state", 0);
			CompoundTag data = b.getCompound("nbt").orElse(null);
			List<BlockDef> first = palettes.get(0);
			if (state >= 0 && state < first.size() && first.get(state).id().equals(JIGSAW)) {
				String fs = data == null ? "minecraft:air" : data.getStringOr("final_state", "minecraft:air");
				BlockDef fixed;
				try {
					fixed = BlockDef.of(fs);
				} catch (BlueprintException ex) {
					fixed = BlockDef.AIR;
				}
				blocks.add(new Block(x, y, z, state, null, fixed));
				continue;
			}
			blocks.add(new Block(x, y, z, state, data == null ? null : data.toString(), null));
		}

		List<Entity> entities = new ArrayList<>();
		ListTag ents = tag.getListOrEmpty("entities");
		for (int i = 0; i < ents.size(); i++) {
			CompoundTag e = ents.getCompoundOrEmpty(i);
			CompoundTag data = e.getCompoundOrEmpty("nbt");
			String type = data.getStringOr("id", "");
			if (type.isEmpty()) continue;
			ListTag pos = e.getListOrEmpty("pos");
			ListTag bp = e.getListOrEmpty("blockPos");
			ListTag rot = data.getListOrEmpty("Rotation");
			double x = pos.getDoubleOr(0, 0), y = pos.getDoubleOr(1, 0), z = pos.getDoubleOr(2, 0);
			entities.add(new Entity(x, y, z, bp.getIntOr(0, (int) Math.floor(x)), bp.getIntOr(1, (int) Math.floor(y)), bp.getIntOr(2, (int) Math.floor(z)),
					type, rot.getFloatOr(0, 0f), data.toString()));
		}
		return new NbtTemplate(sx, sy, sz, List.copyOf(palettes), List.copyOf(blocks), List.copyOf(entities), NbtUtils.getDataVersion(tag, 500));
	}

	private static List<BlockDef> palette(ListTag list, String source) {
		List<BlockDef> out = new ArrayList<>(list.size());
		for (int i = 0; i < list.size(); i++) {
			CompoundTag e = list.getCompoundOrEmpty(i);
			String id = e.getString("id").or(() -> e.getString("Name")).orElse("minecraft:air");
			CompoundTag props = e.getCompound("properties").or(() -> e.getCompound("Properties")).orElse(null);
			TreeMap<String, String> p = new TreeMap<>();
			if (props != null) {
				for (String k : props.keySet()) {
					Tag v = props.get(k);
					p.put(k, v.asString().orElse(v.toString()));
				}
			}
			StringBuilder spec = new StringBuilder(id);
			if (!p.isEmpty()) {
				spec.append('[');
				p.forEach((k, v) -> spec.append(k).append('=').append(v).append(','));
				spec.setCharAt(spec.length() - 1, ']');
			}
			out.add(BlockDef.of(spec.toString()));
		}
		return out;
	}
}
