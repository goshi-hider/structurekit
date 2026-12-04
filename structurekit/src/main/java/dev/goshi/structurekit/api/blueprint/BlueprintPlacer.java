package dev.goshi.structurekit.api.blueprint;

public final class BlueprintPlacer {
	private BlueprintPlacer() {
	}

	public static Box affectedBox(BakedBlueprint baked, int ox, int oy, int oz) {
		TerrainOptions t = baked.terrain();
		int below = t.foundation() != null ? t.foundationMaxDepth() : 0;
		int above = t.clearExtraHeight() >= 0 ? t.clearExtraHeight() : 0;
		return new Box(ox, oy - below, oz, ox + baked.sizeX() - 1, oy + baked.sizeY() - 1 + above, oz + baked.sizeZ() - 1);
	}

	public static void place(BlockWorld world, BakedBlueprint baked, int ox, int oy, int oz, Box clip) {
		TerrainOptions t = baked.terrain();
		int sx = baked.sizeX(), sy = baked.sizeY(), sz = baked.sizeZ();
		int extra = Math.max(t.clearExtraHeight(), 0);
		boolean clearing = t.clearExtraHeight() >= 0;
		boolean waterlog = t.liquid() == LiquidMode.WATERLOG;

		Box volume = new Box(ox, oy, oz, ox + sx - 1, oy + sy - 1 + (clearing ? extra : 0), oz + sz - 1);
		Box world3 = new Box(Integer.MIN_VALUE, world.minY(), Integer.MIN_VALUE, Integer.MAX_VALUE, world.maxYExclusive() - 1, Integer.MAX_VALUE);
		Box r = volume.intersection(clip);
		if (r != null) r = r.intersection(world3);

		if (r != null) {
			for (int y = r.minY(); y <= r.maxY(); y++) {
				int ly = y - oy;
				for (int z = r.minZ(); z <= r.maxZ(); z++) {
					for (int x = r.minX(); x <= r.maxX(); x++) {
						int lx = x - ox, lz = z - oz;
						BlockDef d = ly < sy ? baked.blockAt(lx, ly, lz) : null;
						if (d == null) {
							if (clearing && !world.isAir(x, y, z) && !(waterlog && world.isLiquid(x, y, z))) {
								world.setBlock(x, y, z, BlockDef.AIR, false);
							}
							continue;
						}
						boolean inWater = waterlog && world.isLiquid(x, y, z);
						if (d.isAir()) {
							if (inWater) continue;
							world.setBlock(x, y, z, d, false);
							continue;
						}
						world.setBlock(x, y, z, d, inWater);
						BlockEntityData be = baked.blockEntityAt(lx, ly, lz);
						if (be != null) world.setBlockEntity(x, y, z, be, SkRandom.hash(baked.seed(), lx, ly, lz, 0x100715));
					}
				}
			}
		}

		for (EntitySpec e : baked.entities()) {
			double wx = ox + e.x(), wy = oy + e.y(), wz = oz + e.z();
			if (clip.contains((int) Math.floor(wx), (int) Math.floor(wy), (int) Math.floor(wz))) {
				EntitySpec abs = e.nbt() == null ? e : e.at(e.x(), e.y(), e.z(), e.yaw(), e.nbt().offset(ox, oy, oz));
				world.addEntity(abs, wx, wy, wz, e.yaw(), baked.rotation(), baked.mirror());
			}
		}

		if (t.foundation() != null) foundation(world, baked, ox, oy, oz, clip, t, waterlog);
	}

	private static void foundation(BlockWorld world, BakedBlueprint baked, int ox, int oy, int oz, Box clip, TerrainOptions t, boolean waterlog) {
		int x0 = Math.max(ox, clip.minX()), x1 = Math.min(ox + baked.sizeX() - 1, clip.maxX());
		int z0 = Math.max(oz, clip.minZ()), z1 = Math.min(oz + baked.sizeZ() - 1, clip.maxZ());
		for (int z = z0; z <= z1; z++) {
			for (int x = x0; x <= x1; x++) {
				BlockDef base = baked.blockAt(x - ox, 0, z - oz);
				if (base == null || base.isAir()) continue;
				for (int depth = 1; depth <= t.foundationMaxDepth(); depth++) {
					int y = oy - depth;
					if (y < world.minY() || y < clip.minY() || y > clip.maxY()) break;
					if (world.isSolidGround(x, y, z)) break;
					BlockDef d = baked.palette().resolve(t.foundation(), SkRandom.hash(baked.seed(), x, y, z, 0xf00d));
					world.setBlock(x, y, z, d, waterlog && world.isLiquid(x, y, z));
				}
			}
		}
	}
}
