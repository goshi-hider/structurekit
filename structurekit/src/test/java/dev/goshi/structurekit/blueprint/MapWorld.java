package dev.goshi.structurekit.blueprint;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.EntitySpec;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class MapWorld implements BlockWorld {
	public final Map<String, String> blocks = new TreeMap<>();
	public final Map<String, Integer> writeCount = new HashMap<>();
	public final Map<String, BlockEntityData> blockEntities = new TreeMap<>();
	public final List<String> entities = new ArrayList<>();

	static int ground(int x, int z) { return 60 + Math.floorMod(x * 7 + z * 13, 4); }

	private static boolean pond(int x, int z) { return x >= 100 && x < 108; }

	private static String key(int x, int y, int z) { return x + "," + y + "," + z; }

	private String current(int x, int y, int z) {
		String k = key(x, y, z);
		String v = blocks.get(k);
		if (v != null) return v;
		if (y <= ground(x, z)) return "minecraft:stone";
		if (pond(x, z) && y <= 62) return "minecraft:water";
		return "minecraft:air";
	}

	@Override public int minY() { return 0; }
	@Override public int maxYExclusive() { return 128; }
	@Override public boolean isAir(int x, int y, int z) { return current(x, y, z).equals("minecraft:air"); }
	@Override public boolean isLiquid(int x, int y, int z) { return current(x, y, z).equals("minecraft:water"); }
	@Override public boolean isSolidGround(int x, int y, int z) { return current(x, y, z).equals("minecraft:stone"); }

	@Override
	public void setBlock(int x, int y, int z, BlockDef def, boolean waterlog) {
		String k = key(x, y, z);
		writeCount.merge(k, 1, Integer::sum);
		blocks.put(k, waterlog ? def.with("waterlogged", true).toString() : def.toString());
	}

	@Override
	public void setBlockEntity(int x, int y, int z, BlockEntityData data, long lootSeed) {
		blockEntities.put(key(x, y, z), data instanceof BlockEntityData.Loot l && l.seed() == null
				? new BlockEntityData.Loot(l.lootTable(), lootSeed) : data);
	}

	@Override
	public void addEntity(EntitySpec spec, double x, double y, double z, float yaw) {
		entities.add(spec.typeId() + "@" + x + "," + y + "," + z + "/" + yaw);
	}

	public int maxWrites() { return writeCount.values().stream().mapToInt(Integer::intValue).max().orElse(0); }
}
