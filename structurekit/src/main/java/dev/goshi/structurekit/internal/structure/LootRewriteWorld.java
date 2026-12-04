package dev.goshi.structurekit.internal.structure;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.EntitySpec;
import dev.goshi.structurekit.api.blueprint.LootRef;
import dev.goshi.structurekit.api.structure.LootHook;
import net.minecraft.resources.Identifier;

import java.util.List;

public final class LootRewriteWorld implements BlockWorld {
	private final BlockWorld inner;
	private final Identifier blueprintId;
	private final List<LootHook> hooks;

	public LootRewriteWorld(BlockWorld inner, Identifier blueprintId, List<LootHook> hooks) {
		this.inner = inner;
		this.blueprintId = blueprintId;
		this.hooks = hooks;
	}

	public static String rewrite(String table, Identifier blueprintId, List<LootHook> hooks) {
		LootRef ref = new LootRef(table);
		for (LootHook h : hooks) {
			LootRef next = h.apply(blueprintId, ref);
			if (next != null) ref = next;
		}
		return ref.id();
	}

	@Override public int minY() { return inner.minY(); }
	@Override public int maxYExclusive() { return inner.maxYExclusive(); }
	@Override public boolean isAir(int x, int y, int z) { return inner.isAir(x, y, z); }
	@Override public boolean isLiquid(int x, int y, int z) { return inner.isLiquid(x, y, z); }
	@Override public boolean isSolidGround(int x, int y, int z) { return inner.isSolidGround(x, y, z); }
	@Override public void setBlock(int x, int y, int z, BlockDef def, boolean waterlog) { inner.setBlock(x, y, z, def, waterlog); }
	@Override public void addEntity(EntitySpec spec, double x, double y, double z, float yaw) { inner.addEntity(spec, x, y, z, yaw); }
	@Override public void addEntity(EntitySpec spec, double x, double y, double z, float yaw, dev.goshi.structurekit.api.blueprint.Rot rot, dev.goshi.structurekit.api.blueprint.Mirror mirror) { inner.addEntity(spec, x, y, z, yaw, rot, mirror); }

	@Override
	public void setBlockEntity(int x, int y, int z, BlockEntityData data, long lootSeed) {
		if (data instanceof BlockEntityData.Loot loot) {
			String table = rewrite(loot.lootTable(), blueprintId, hooks);
			if (!table.equals(loot.lootTable())) data = new BlockEntityData.Loot(table, loot.seed());
		}
		inner.setBlockEntity(x, y, z, data, lootSeed);
	}
}
