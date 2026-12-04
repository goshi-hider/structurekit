package dev.goshi.structurekit.api.blueprint;

@FunctionalInterface
public interface BlockSource {
	BlockDef resolve(BuildContext ctx, int x, int y, int z);

	static BlockSource randomOf(BlockSource... sources) {
		if (sources.length == 0) throw new IllegalArgumentException("randomOf needs at least one source");
		BlockSource[] copy = sources.clone();
		return (ctx, x, y, z) -> {
			int i = (int) Long.remainderUnsigned(ctx.hash(x, y, z, 0x5eed), copy.length);
			return copy[i].resolve(ctx, x, y, z);
		};
	}

	static BlockSource chance(double probability, BlockSource common, BlockSource rare) {
		return (ctx, x, y, z) -> {
			double r = (ctx.hash(x, y, z, 0xc4a9ce) >>> 11) * 0x1.0p-53;
			return (r < probability ? rare : common).resolve(ctx, x, y, z);
		};
	}
}
