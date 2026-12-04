package dev.goshi.structurekit.internal.processor;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.EntitySpec;
import dev.goshi.structurekit.api.blueprint.SkRandom;
import dev.goshi.structurekit.api.processor.BlockProcessor;
import dev.goshi.structurekit.api.processor.ProcessorContext;
import dev.goshi.structurekit.internal.SkLog;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ProcessorWorld implements BlockWorld {
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private final BlockWorld inner;
	private final List<BlockProcessor> processors;
	private final Ctx ctx;
	private long lastPos = Long.MIN_VALUE;
	private BlockDef lastBlock;
	private boolean lastSkipped;

	public ProcessorWorld(BlockWorld inner, List<BlockProcessor> processors, Identifier blueprint, long seed, int ox, int oy, int oz) {
		this.inner = inner;
		this.processors = List.copyOf(processors);
		this.ctx = new Ctx(blueprint, seed, ox, oy, oz);
	}

	public static BlockWorld wrap(BlockWorld world, List<BlockProcessor> processors, Identifier blueprint, long seed, int ox, int oy, int oz) {
		return processors == null || processors.isEmpty() ? world : new ProcessorWorld(world, processors, blueprint, seed, ox, oy, oz);
	}

	@Override public int minY() { return inner.minY(); }
	@Override public int maxYExclusive() { return inner.maxYExclusive(); }
	@Override public boolean isAir(int x, int y, int z) { return inner.isAir(x, y, z); }
	@Override public boolean isLiquid(int x, int y, int z) { return inner.isLiquid(x, y, z); }
	@Override public boolean isSolidGround(int x, int y, int z) { return inner.isSolidGround(x, y, z); }
	@Override public void addEntity(EntitySpec spec, double x, double y, double z, float yaw) { inner.addEntity(spec, x, y, z, yaw); }
	@Override public void addEntity(EntitySpec spec, double x, double y, double z, float yaw, dev.goshi.structurekit.api.blueprint.Rot rot, dev.goshi.structurekit.api.blueprint.Mirror mirror) { inner.addEntity(spec, x, y, z, yaw, rot, mirror); }

	@Override
	public void setBlock(int x, int y, int z, BlockDef def, boolean waterlog) {
		BlockDef out = def;
		for (int i = 0; i < processors.size() && out != null; i++) {
			ctx.at(x, y, z, def, i);
			out = run(processors.get(i), out);
		}
		lastPos = key(x, y, z);
		lastSkipped = out == null;
		lastBlock = out;
		if (out == null) return;
		inner.setBlock(x, y, z, out, waterlog);
		BlockEntityData extra = blockEntity(x, y, z, out, null);
		if (extra != null) inner.setBlockEntity(x, y, z, extra, SkRandom.hash(ctx.seed, x, y, z, 0x10071));
	}

	@Override
	public void setBlockEntity(int x, int y, int z, BlockEntityData data, long lootSeed) {
		boolean same = key(x, y, z) == lastPos;
		if (same && lastSkipped) return;
		BlockEntityData out = same ? blockEntity(x, y, z, lastBlock, data) : data;
		if (out != null) inner.setBlockEntity(x, y, z, out, lootSeed);
	}

	private BlockEntityData blockEntity(int x, int y, int z, BlockDef block, BlockEntityData data) {
		BlockEntityData out = data;
		for (int i = 0; i < processors.size(); i++) {
			ctx.at(x, y, z, block, i);
			try {
				out = processors.get(i).blockEntity(ctx, block, out);
			} catch (RuntimeException e) {
				failed(processors.get(i), e);
			}
		}
		return out;
	}

	private BlockDef run(BlockProcessor p, BlockDef in) {
		try {
			return p.process(ctx, in);
		} catch (RuntimeException e) {
			failed(p, e);
			return in;
		}
	}

	private void failed(BlockProcessor p, RuntimeException e) {
		if (WARNED.add(ctx.blueprint + "|" + p.describe())) {
			SkLog.error("Block processor '" + p.describe() + "' threw while placing " + ctx.blueprint + "; it is skipped for that block (logged once)", e);
		}
	}

	private static long key(int x, int y, int z) {
		return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | (y & 0xFFFL);
	}

	private static final class Ctx implements ProcessorContext {
		final Identifier blueprint;
		final long seed;
		final int ox, oy, oz;
		int x, y, z, index;
		BlockDef original;

		Ctx(Identifier blueprint, long seed, int ox, int oy, int oz) {
			this.blueprint = blueprint;
			this.seed = seed;
			this.ox = ox;
			this.oy = oy;
			this.oz = oz;
		}

		void at(int x, int y, int z, BlockDef original, int index) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.original = original;
			this.index = index;
		}

		@Override public Identifier blueprintId() { return blueprint; }
		@Override public int x() { return x; }
		@Override public int y() { return y; }
		@Override public int z() { return z; }
		@Override public int localX() { return x - ox; }
		@Override public int localY() { return y - oy; }
		@Override public int localZ() { return z - oz; }
		@Override public long seed() { return seed; }
		@Override public BlockDef original() { return original; }
		@Override public double roll() { return unit(SkRandom.hash(seed, x, y, z, 0x5EED00 + index)); }
		@Override public double roll2() { return unit(SkRandom.hash(seed, x, y, z, 0x7A1100 + index)); }

		private static double unit(long h) {
			return (h >>> 11) * 0x1.0p-53;
		}
	}
}
