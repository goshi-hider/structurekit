package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.internal.event.PieceEvents;
import dev.goshi.structurekit.internal.SkStats;
import dev.goshi.structurekit.api.event.PieceSource;
import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.structure.PlacedPiece;
import dev.goshi.structurekit.api.structure.StructureDefinition;
import dev.goshi.structurekit.internal.structure.Callbacks;
import dev.goshi.structurekit.api.attach.Attachment;
import dev.goshi.structurekit.internal.attach.AttachmentRegistry;
import dev.goshi.structurekit.internal.processor.ProcessorWorld;
import dev.goshi.structurekit.internal.structure.LootRewriteWorld;
import dev.goshi.structurekit.internal.structure.StructureRegistry;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.SkLog;
import dev.goshi.structurekit.internal.piece.PieceData;
import dev.goshi.structurekit.internal.piece.PieceResolver;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class BlueprintPiece extends StructurePiece {
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private static final String K_STRUCT = "sk_struct", K_SSEED = "sk_sseed", K_INDEX = "sk_idx", K_ATTACH = "sk_attach";

	private final PieceData data;
	private final Identifier structureId;
	private final long structureSeed;
	private final int index;
	private final Identifier attachmentId;
	private volatile PieceResolver.Resolution resolution;

	public BlueprintPiece(PieceData data) {
		this(data, null, 0L, 0);
	}

	public BlueprintPiece(PieceData data, Identifier structureId, long structureSeed, int index) {
		this(data, structureId, structureSeed, index, null);
	}

	private BlueprintPiece(PieceData data, Identifier structureId, long structureSeed, int index, Identifier attachmentId) {
		super(SkPieceTypes.blueprint(), 0, toBox(data.bounds()));
		this.data = data;
		this.structureId = structureId;
		this.structureSeed = structureSeed;
		this.index = index;
		this.attachmentId = attachmentId;
	}

	public static BlueprintPiece attached(PieceData data, Identifier attachmentId) {
		return new BlueprintPiece(data, null, 0L, 0, attachmentId);
	}

	public static BlueprintPiece of(BakedBlueprint baked, int x, int y, int z) {
		return new BlueprintPiece(PieceData.create(baked, x, y, z));
	}

	public static BlueprintPiece load(CompoundTag tag) {
		List<String> warnings = new ArrayList<>();
		PieceData data = PieceData.read(new TagData(tag), warnings);
		if (data == null) {
			data = new PieceData(Identifier.fromNamespaceAndPath("structurekit", "invalid_piece"), 0, 0, 0, Rot.NONE, Mirror.NONE, 0L, null,
					new Box(0, 0, 0, 0, 0, 0), 0, 0, 0);
		}
		for (String w : warnings) warnOnce("load:" + data.blueprintId() + ":" + w, "Blueprint piece {}: {}", data.blueprintId(), w);
		TagData in = new TagData(tag);
		Identifier structure = in.has(K_STRUCT) ? Identifier.tryParse(in.getString(K_STRUCT)) : null;
		Identifier attachment = in.has(K_ATTACH) ? Identifier.tryParse(in.getString(K_ATTACH)) : null;
		return new BlueprintPiece(data, structure, in.has(K_SSEED) ? in.getLong(K_SSEED) : 0L, in.has(K_INDEX) ? in.getInt(K_INDEX) : 0, attachment);
	}

	public PieceData data() { return data; }

	public Identifier structureId() { return structureId; }

	public long structureSeed() { return structureSeed; }

	public Identifier attachmentId() { return attachmentId; }

	public int index() { return index; }

	public PlacedPiece placed() {
		return new PlacedPiece(data.blueprintId(), data.bounds(), data.x(), data.y(), data.z(), data.rot());
	}

	private static BoundingBox toBox(Box b) {
		return new BoundingBox(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ());
	}

	private PieceResolver.Resolution resolution() {
		PieceResolver.Resolution r = resolution;
		if (r == null) {
			r = PieceResolver.resolve(data, BlueprintRegistry.global());
			resolution = r;
			if (r instanceof PieceResolver.Unresolved u) {
				warnOnce("unresolved:" + data.blueprintId(), "Skipping blueprint piece at {},{},{}: {}. The piece keeps its data and will generate again if the blueprint returns.",
						data.x(), data.y(), data.z(), u.reason());
			} else if (r instanceof PieceResolver.Resolved ok) {
				for (String w : ok.warnings()) warnOnce("warn:" + data.blueprintId() + ":" + w, "Blueprint piece {}: {}", data.blueprintId(), w);
			}
		}
		return r;
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		data.write(new TagData(tag));
		if (structureId != null) {
			tag.putString(K_STRUCT, structureId.toString());
			tag.putLong(K_SSEED, structureSeed);
			tag.putInt(K_INDEX, index);
		}
		if (attachmentId != null) tag.putString(K_ATTACH, attachmentId.toString());
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random,
							BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
		if (resolution() instanceof PieceResolver.Resolved resolved) {
			McBlockWorld world = new McBlockWorld(level);
			Box chunk = new Box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
			StructureDefinition def = structureId == null ? null : StructureRegistry.global().find(structureId).orElse(null);
			BlockWorld target = def != null && !def.lootHooks().isEmpty() ? new LootRewriteWorld(world, data.blueprintId(), def.lootHooks()) : world;
			if (def != null) target = ProcessorWorld.wrap(target, def.processors(), data.blueprintId(), data.seed(), data.x(), data.y(), data.z());
			if (attachmentId != null) {
				Attachment a = AttachmentRegistry.global().find(attachmentId).orElse(null);
				if (a != null) target = ProcessorWorld.wrap(target, a.processors(), data.blueprintId(), data.seed(), data.x(), data.y(), data.z());
			}
			long t0 = System.nanoTime();
			PieceResolver.place(target, data, resolved, chunk);
			SkStats.write(System.nanoTime() - t0);
			if (def != null) Callbacks.piece(def, placed(), index, SkRandomSeeds.piece(structureSeed, index), chunk, world, level);
			PieceSource source = attachmentId != null ? PieceSource.ATTACHMENT : structureId != null ? PieceSource.STRUCTURE : PieceSource.EVENT;
			PieceEvents.placed(data, source, structureId, attachmentId, chunk, world, level);
		}
	}

	private static void warnOnce(String key, String message, Object... args) {
		if (WARNED.add(key)) SkLog.warn(message, args);
	}
}
