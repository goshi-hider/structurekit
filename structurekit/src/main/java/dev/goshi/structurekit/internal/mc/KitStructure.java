package dev.goshi.structurekit.internal.mc;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.SkRandom;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.api.structure.HeightRule;
import dev.goshi.structurekit.api.structure.PlacedPiece;
import dev.goshi.structurekit.api.structure.StructureDefinition;
import dev.goshi.structurekit.internal.SkLog;
import dev.goshi.structurekit.internal.piece.PieceData;
import dev.goshi.structurekit.internal.room.ThemeRegistry;
import dev.goshi.structurekit.internal.structure.Callbacks;
import dev.goshi.structurekit.internal.structure.LayoutPlanner;
import dev.goshi.structurekit.internal.structure.StructureRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class KitStructure extends Structure {
	public static final MapCodec<KitStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Structure.settingsCodec(i),
			Identifier.CODEC.fieldOf("definition").forGetter(KitStructure::definitionId)
	).apply(i, KitStructure::new));

	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private final Identifier definitionId;

	public KitStructure(StructureSettings settings, Identifier definitionId) {
		super(settings);
		this.definitionId = definitionId;
	}

	public Identifier definitionId() { return definitionId; }

	@Override
	public StructureType<?> type() {
		return SkPieceTypes.kitStructure();
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
		StructureDefinition def = StructureRegistry.global().find(definitionId).orElse(null);
		if (def == null) {
			warnOnce("missing:" + definitionId, "Structure definition {} is not registered (mod removed?); it does not generate", definitionId);
			return Optional.empty();
		}
		try {
			return start(def, ctx);
		} catch (RuntimeException e) {
			if (WARNED.add("crash:" + definitionId)) SkLog.error("Structure " + definitionId + " failed to plan a start; skipped", e);
			return Optional.empty();
		}
	}

	private Optional<GenerationStub> start(StructureDefinition def, GenerationContext ctx) {
		ChunkPos cp = ctx.chunkPos();
		long seed = ctx.random().nextLong();
		LayoutPlanner.Plan plan = LayoutPlanner.plan(def, seed, StructureKit.config().retryBudget());
		if (plan.rooms() != null) {
			ThemeRegistry.global().recordLast(plan.rooms());
			if (plan.rooms().fallback() && WARNED.add("fallback:" + def.id())) {
				SkLog.warn("Structure {} (theme {}): could not satisfy every rule within {} attempt(s); using a smaller layout ({}). Logged once.",
						def.id(), def.theme().id(), plan.rooms().attempts(), String.join("; ", plan.rooms().problems()));
			}
		}
		Box b = plan.bounds();
		int ox = cp.getMiddleBlockX() - (b.minX() + b.maxX()) / 2;
		int oz = cp.getMiddleBlockZ() - (b.minZ() + b.maxZ()) / 2;
		LayoutPlanner.PlannedPiece start = plan.pieces().get(0);
		int x0 = ox + start.x(), z0 = oz + start.z(), x1 = x0 + start.sizeX() - 1, z1 = z0 + start.sizeZ() - 1;
		int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;

		Integer floor = floorY(def, ctx, start, x0, z0, x1, z1, cx, cz, new SkRandom(SkRandom.mix(seed ^ 0x4E16E7L)));
		if (floor == null) return Optional.empty();
		int oy = floor - start.y();

		LevelHeightAccessor h = ctx.heightAccessor();
		int below = 0;
		for (LayoutPlanner.PlannedPiece p : plan.pieces()) {
			if (p.blueprint().terrain().foundation() != null) below = Math.max(below, p.blueprint().terrain().foundationMaxDepth());
		}
		if (oy + b.minY() - below < h.getMinY() || oy + b.maxY() >= h.getMinY() + h.getHeight()) return Optional.empty();

		if (def.condition() != null && Conditions.evaluate(def.condition(), McFacts.structureStart(ctx, cx, floor, cz)) == Conditions.Result.FALSE) {
			return Optional.empty();
		}

		List<LayoutPlanner.PlannedPiece> pieces = plan.pieces();
		Identifier id = def.id();
		return Optional.of(new GenerationStub(new BlockPos(cx, floor, cz), builder -> {
			for (int i = 0; i < pieces.size(); i++) {
				LayoutPlanner.PlannedPiece p = pieces.get(i);
				BakedBlueprint baked;
				try {
					baked = p.blueprint().bake(p.seed(), p.palette(), p.rot(), Mirror.NONE);
				} catch (BlueprintException e) {
					warnOnce("bake:" + p.blueprint().id(), "Structure {}: piece {} skipped: {}", id, p.blueprint().id(), e.getMessage());
					continue;
				}
				builder.addPiece(new BlueprintPiece(PieceData.create(baked, ox + p.x(), oy + p.y(), oz + p.z()), id, seed, i));
			}
			SkLog.debug(() -> "Structure " + id + " starts at " + cx + "," + floor + "," + cz + " with " + pieces.size() + " piece(s)");
		}));
	}

	private static Integer floorY(StructureDefinition def, GenerationContext ctx, LayoutPlanner.PlannedPiece start,
								  int x0, int z0, int x1, int z1, int cx, int cz, SkRandom rnd) {
		ChunkGenerator gen = ctx.chunkGenerator();
		LevelHeightAccessor h = ctx.heightAccessor();
		int bury = start.blueprint().terrain().buryDepth();
		return switch (def.height()) {
			case HeightRule.Surface s -> {
				Heightmap.Types type = s.oceanFloor() ? Heightmap.Types.OCEAN_FLOOR_WG : Heightmap.Types.WORLD_SURFACE_WG;
				if (def.avoidWater() && isWater(ctx, cx, cz)) yield null;
				yield lowest(ctx, type, x0, z0, x1, z1) - bury + s.offset();
			}
			case HeightRule.FixedRange r -> rnd.nextInt(r.minY(), r.maxY());
			case HeightRule.BelowSurface r -> {
				if (def.avoidWater() && isWater(ctx, cx, cz)) yield null;
				yield lowest(ctx, Heightmap.Types.WORLD_SURFACE_WG, x0, z0, x1, z1) - rnd.nextInt(r.minDepth(), r.maxDepth());
			}
			case HeightRule.CavernFloor r -> {
				NoiseColumn col = gen.getBaseColumn(cx, cz, h, ctx.randomState());
				for (int y = r.maxY(); y >= r.minY(); y--) {
					if (solid(col.getBlock(y - 1)) && col.getBlock(y).isAir() && col.getBlock(y + 1).isAir()) yield y;
				}
				yield null;
			}
			case HeightRule.CavernCeiling r -> {
				NoiseColumn col = gen.getBaseColumn(cx, cz, h, ctx.randomState());
				for (int y = r.minY(); y <= r.maxY(); y++) {
					if (col.getBlock(y).isAir() && solid(col.getBlock(y + 1))) yield y - (start.blueprint().sizeY() - 1);
				}
				yield null;
			}
		};
	}

	private static boolean solid(BlockState s) {
		return !s.isAir() && s.getFluidState().isEmpty();
	}

	private static boolean isWater(GenerationContext ctx, int x, int z) {
		int surface = ctx.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
		int floor = ctx.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
		return floor < surface;
	}

	private static int lowest(GenerationContext ctx, Heightmap.Types type, int x0, int z0, int x1, int z1) {
		ChunkGenerator g = ctx.chunkGenerator();
		int a = g.getBaseHeight(x0, z0, type, ctx.heightAccessor(), ctx.randomState());
		int b = g.getBaseHeight(x1, z0, type, ctx.heightAccessor(), ctx.randomState());
		int c = g.getBaseHeight(x0, z1, type, ctx.heightAccessor(), ctx.randomState());
		int d = g.getBaseHeight(x1, z1, type, ctx.heightAccessor(), ctx.randomState());
		return Math.min(Math.min(a, b), Math.min(c, d));
	}

	@Override
	public void afterPlace(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random,
						   BoundingBox chunkBox, ChunkPos chunkPos, PiecesContainer pieces) {
		StructureDefinition def = StructureRegistry.global().find(definitionId).orElse(null);
		if (def == null || def.structureCallbacks().isEmpty()) return;
		List<PlacedPiece> placed = new ArrayList<>();
		long seed = 0L;
		for (StructurePiece p : pieces.pieces()) {
			if (p instanceof BlueprintPiece bp) {
				placed.add(bp.placed());
				seed = bp.structureSeed();
			}
		}
		BoundingBox bb = pieces.calculateBoundingBox();
		Callbacks.structure(def, List.copyOf(placed), new Box(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ()), seed,
				new Box(chunkBox.minX(), chunkBox.minY(), chunkBox.minZ(), chunkBox.maxX(), chunkBox.maxY(), chunkBox.maxZ()), new McBlockWorld(level), level);
	}

	private static void warnOnce(String key, String message, Object... args) {
		if (WARNED.add(key)) SkLog.warn(message, args);
	}
}
