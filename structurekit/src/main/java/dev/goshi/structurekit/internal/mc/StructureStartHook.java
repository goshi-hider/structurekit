package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.api.attach.Attachment;
import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.SkRandom;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.api.event.StructureGeneratedContext;
import dev.goshi.structurekit.api.event.StructureKitEvents;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.SkLog;
import dev.goshi.structurekit.internal.SkStats;
import dev.goshi.structurekit.internal.attach.AttachmentPlanner;
import dev.goshi.structurekit.internal.attach.AttachmentRegistry;
import dev.goshi.structurekit.internal.piece.PieceData;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public final class StructureStartHook {
	private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

	private static final int REACH_CHUNKS = 8;

	private StructureStartHook() {
	}

	public static StructureStart apply(StructureStart start, Holder<Structure> holder, ResourceKey<Level> dimension, RegistryAccess registries,
									   ChunkGenerator generator, BiomeSource biomeSource, Climate.Sampler sampler, RandomState randomState,
									   StructureTemplateManager templates, long worldSeed, ChunkPos chunkPos, LevelHeightAccessor height,
									   Predicate<Holder<Biome>> biomeTest) {
		if (start == null || !start.isValid()) return start;
		Identifier structureId = holder.unwrapKey().map(ResourceKey::identifier).orElse(null);
		if (structureId == null) return start;
		long t0 = System.nanoTime();
		int attached = 0, added = 0;
		boolean cancelled = false;
		try {
			List<StructurePiece> all = new ArrayList<>(start.getPieces());
			Box reach = new Box(chunkPos.getMinBlockX() - REACH_CHUNKS * 16, height.getMinY(), chunkPos.getMinBlockZ() - REACH_CHUNKS * 16,
					chunkPos.getMaxBlockX() + REACH_CHUNKS * 16, height.getMaxY(), chunkPos.getMaxBlockZ() + REACH_CHUNKS * 16);
			long seed = SkRandom.mix(worldSeed ^ SkRandom.mix(chunkPos.x() * 0x632BE59BD9B4E019L + chunkPos.z() * 0x9E3779B97F4A7C15L)
					^ structureId.toString().hashCode());

			if (!AttachmentRegistry.global().isEmpty()) {
				attached = attach(all, holder, structureId, dimension, registries, generator, biomeSource, sampler, randomState, templates,
						worldSeed, chunkPos, height, biomeTest, reach, seed, start);
			}

			List<StructureGeneratedContext.PieceInfo> infos = new ArrayList<>(all.size());
			Box bounds = null;
			for (StructurePiece p : all) {
				Box b = box(p.getBoundingBox());
				bounds = bounds == null ? b : union(bounds, b);
				Identifier type = BuiltInRegistries.STRUCTURE_PIECE.getKey(p.getType());
				infos.add(p instanceof BlueprintPiece bp
						? new StructureGeneratedContext.PieceInfo(type == null ? "?" : type.toString(), b, bp.data().blueprintId(), bp.attachmentId())
						: new StructureGeneratedContext.PieceInfo(type == null ? "?" : type.toString(), b, null, null));
			}
			StructureGeneratedContext ctx = new StructureGeneratedContext(structureId, dimension.identifier(), chunkPos.x(), chunkPos.z(),
					bounds == null ? box(start.getBoundingBox()) : bounds, infos, seed, reach, id -> BlueprintRegistry.get(id).isPresent());
			StructureKitEvents.STRUCTURE_GENERATED.invoker().onStructureGenerated(ctx);
			if (ctx.isCancelled()) {
				cancelled = true;
				SkLog.debug(() -> "Structure " + structureId + " at chunk " + chunkPos + " cancelled by a STRUCTURE_GENERATED listener");
				return StructureStart.INVALID_START;
			}
			for (StructureGeneratedContext.AddedPiece p : ctx.addedPieces()) {
				all.add(new BlueprintPiece(PieceData.create(p.baked(), p.x(), p.y(), p.z()), null, 0L, 0));
				added++;
			}
			if (attached == 0 && added == 0) return start;
			return new StructureStart(start.getStructure(), chunkPos, start.getReferences(), new PiecesContainer(all));
		} catch (RuntimeException e) {
			if (LOGGED.add("crash:" + structureId)) SkLog.error("StructureKit's start hook failed for " + structureId + "; the structure generates unchanged (logged once)", e);
			return start;
		} finally {
			SkStats.start(System.nanoTime() - t0, cancelled, attached, added);
		}
	}

	private static int attach(List<StructurePiece> all, Holder<Structure> holder, Identifier structureId, ResourceKey<Level> dimension,
							  RegistryAccess registries, ChunkGenerator generator, BiomeSource biomeSource, Climate.Sampler sampler,
							  RandomState randomState, StructureTemplateManager templates, long worldSeed, ChunkPos chunkPos,
							  LevelHeightAccessor height, Predicate<Holder<Biome>> biomeTest, Box reach, long seed, StructureStart start) {
		List<Attachment> attachments = AttachmentRegistry.global().forStructure(structureId, tag -> holder.is(TagKey.create(Registries.STRUCTURE, tag)));
		if (attachments.isEmpty()) return 0;
		List<AttachmentPlanner.ExistingPiece> pieces = new ArrayList<>();
		for (StructurePiece p : all) {
			Identifier type = BuiltInRegistries.STRUCTURE_PIECE.getKey(p.getType());
			pieces.add(new AttachmentPlanner.ExistingPiece(type == null ? "?" : type.toString(), box(p.getBoundingBox())));
		}
		Structure.GenerationContext ctx = new Structure.GenerationContext(registries, generator, biomeSource, sampler, randomState, templates,
				worldSeed, chunkPos, height, biomeTest);
		Map<Long, Integer> surface = new HashMap<>();
		AttachmentPlanner.Env env = new AttachmentPlanner.Env() {
			@Override
			public int surfaceY(int x, int z) {
				return surface.computeIfAbsent(((long) x << 32) ^ (z & 0xffffffffL),
						k -> generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, height, randomState));
			}

			@Override
			public boolean allowed(Attachment a, int x, int y, int z) {
				return Conditions.evaluate(a.condition(), McFacts.structureStart(ctx, x, y, z).dimension(dimension.identifier())) != Conditions.Result.FALSE;
			}
		};
		List<AttachmentPlanner.Placement> plan = AttachmentPlanner.plan(attachments, pieces, box(start.getBoundingBox()), reach, seed, env);
		int added = 0;
		for (AttachmentPlanner.Placement p : plan) {
			BakedBlueprint baked;
			try {
				baked = p.blueprint().bake(p.seed(), p.palette(), p.rot(), Mirror.NONE);
			} catch (BlueprintException e) {
				if (LOGGED.add("bake:" + p.blueprint().id())) SkLog.warn("Attachment {}: blueprint {} skipped: {}", p.attachment().id(), p.blueprint().id(), e.getMessage());
				continue;
			}
			all.add(BlueprintPiece.attached(PieceData.create(baked, p.x(), p.y(), p.z()), p.attachment().id()));
			added++;
			if (LOGGED.add("placed:" + p.attachment().id())) {
				SkLog.info("Attachment {} added {} to {} at {}, {}, {} (logged once per attachment)", p.attachment().id(), p.blueprint().id(),
						structureId, p.x(), p.y(), p.z());
			}
		}
		int n = added;
		if (n > 0) SkLog.debug(() -> "Structure " + structureId + " at chunk " + chunkPos + ": " + n + " attachment piece(s) added");
		return added;
	}

	private static Box box(BoundingBox b) {
		return new Box(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ());
	}

	private static Box union(Box a, Box b) {
		return new Box(Math.min(a.minX(), b.minX()), Math.min(a.minY(), b.minY()), Math.min(a.minZ(), b.minZ()),
				Math.max(a.maxX(), b.maxX()), Math.max(a.maxY(), b.maxY()), Math.max(a.maxZ(), b.maxZ()));
	}
}
