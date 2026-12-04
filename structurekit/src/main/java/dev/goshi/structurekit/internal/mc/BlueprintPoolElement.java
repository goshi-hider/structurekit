package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.internal.event.PieceEvents;
import dev.goshi.structurekit.internal.SkStats;
import dev.goshi.structurekit.api.event.PieceSource;
import dev.goshi.structurekit.api.processor.BlockProcessor;
import dev.goshi.structurekit.internal.processor.ProcessorWorld;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.api.blueprint.BlueprintPlacer;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.blueprint.SkRandom;
import dev.goshi.structurekit.api.condition.Condition;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.internal.inject.InjectionPlan;
import dev.goshi.structurekit.internal.inject.InjectionRegistry;
import dev.goshi.structurekit.api.inject.JigsawSpec;
import dev.goshi.structurekit.api.inject.ProcessorChoice;
import dev.goshi.structurekit.api.inject.Projection;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.SkLog;
import dev.goshi.structurekit.internal.inject.ElementSpec;
import dev.goshi.structurekit.internal.inject.JigsawLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.JigsawBlockEntity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class BlueprintPoolElement extends StructurePoolElement {
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private static final Codec<Facing> FACING = Codec.STRING.xmap(s -> {
		Facing f = Facing.parse(s);
		return f != null ? f : Facing.NORTH;
	}, Facing::getName);

	private static final Codec<JigsawSpec> JIGSAW = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("x").forGetter(JigsawSpec::x),
			Codec.INT.fieldOf("y").forGetter(JigsawSpec::y),
			Codec.INT.fieldOf("z").forGetter(JigsawSpec::z),
			FACING.fieldOf("facing").forGetter(JigsawSpec::facing),
			FACING.optionalFieldOf("top", Facing.UP).forGetter(JigsawSpec::top),
			Identifier.CODEC.fieldOf("name").forGetter(JigsawSpec::name),
			Identifier.CODEC.optionalFieldOf("target").forGetter(j -> Optional.of(j.target())),
			Identifier.CODEC.optionalFieldOf("pool", JigsawSpec.EMPTY_POOL).forGetter(JigsawSpec::pool),
			Codec.BOOL.optionalFieldOf("rollable", false).forGetter(JigsawSpec::rollable),
			Codec.INT.optionalFieldOf("placement_priority", 0).forGetter(JigsawSpec::placementPriority),
			Codec.INT.optionalFieldOf("selection_priority", 0).forGetter(JigsawSpec::selectionPriority)
	).apply(i, BlueprintPoolElement::jigsaw));

	public static final MapCodec<BlueprintPoolElement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Identifier.CODEC.fieldOf("blueprint").forGetter(e -> e.spec.blueprintId()),
			Identifier.CODEC.optionalFieldOf("palette").forGetter(e -> Optional.ofNullable(e.spec.paletteId())),
			Codec.INT.listOf().optionalFieldOf("size").forGetter(e -> Optional.of(List.of(e.spec.sizeX(), e.spec.sizeY(), e.spec.sizeZ()))),
			JIGSAW.listOf().optionalFieldOf("jigsaws", List.of()).forGetter(e -> e.spec.jigsaws()),
			Identifier.CODEC.optionalFieldOf("processors").forGetter(e -> Optional.ofNullable(e.processorList)),
			Identifier.CODEC.optionalFieldOf("injection").forGetter(e -> Optional.ofNullable(e.source)),
			Identifier.CODEC.optionalFieldOf("pool").forGetter(e -> Optional.ofNullable(e.pool)),
			StructurePoolElement.<BlueprintPoolElement>projectionCodec()
	).apply(i, BlueprintPoolElement::decode));

	private final ElementSpec spec;
	private final Identifier processorList;
	private final Identifier source;
	private final Identifier pool;
	private final List<JigsawLayout.Placed>[] layouts;
	private volatile Optional<Condition> condition;
	private volatile List<BlockProcessor> blockProcessors;

	public BlueprintPoolElement(ElementSpec spec, Identifier processorList, Identifier source) {
		this(spec, processorList, source, null);
	}

	@SuppressWarnings("unchecked")
	public BlueprintPoolElement(ElementSpec spec, Identifier processorList, Identifier source, Identifier pool) {
		super(spec.projection() == Projection.TERRAIN_MATCHING ? StructureTemplatePool.Projection.TERRAIN_MATCHING : StructureTemplatePool.Projection.RIGID);
		this.spec = spec;
		this.processorList = processorList;
		this.source = source;
		this.pool = pool;
		this.layouts = new List[4];
		for (Rot r : Rot.values()) layouts[r.ordinal()] = JigsawLayout.layout(spec, r);
	}

	private static JigsawSpec jigsaw(int x, int y, int z, Facing facing, Facing top, Identifier name, Optional<Identifier> target,
									 Identifier pool, boolean rollable, int placement, int selection) {
		try {
			return new JigsawSpec(x, y, z, facing, top, name, target.orElse(name), pool, rollable, placement, selection);
		} catch (RuntimeException e) {
			return JigsawSpec.of(x, y, z, facing, name).withPool(pool);
		}
	}

	private static BlueprintPoolElement decode(Identifier blueprint, Optional<Identifier> palette, Optional<List<Integer>> size,
											   List<JigsawSpec> jigsaws, Optional<Identifier> processors, Optional<Identifier> source,
											   Optional<Identifier> pool, StructureTemplatePool.Projection projection) {
		int sx = 1, sy = 1, sz = 1;
		if (size.isPresent() && size.get().size() == 3) {
			sx = Math.max(1, size.get().get(0));
			sy = Math.max(1, size.get().get(1));
			sz = Math.max(1, size.get().get(2));
		} else {
			Optional<Blueprint> bp = BlueprintRegistry.get(blueprint);
			if (bp.isPresent()) {
				sx = bp.get().sizeX();
				sy = bp.get().sizeY();
				sz = bp.get().sizeZ();
			} else {
				warnOnce("nosize:" + blueprint, "Blueprint pool element for {} has no size and the blueprint is not registered; using 1x1x1", blueprint);
			}
		}
		List<JigsawSpec> js = jigsaws.isEmpty() ? List.of(JigsawSpec.of(sx / 2, 0, sz / 2, Facing.DOWN, JigsawSpec.EMPTY_POOL)) : jigsaws;
		Projection p = projection == StructureTemplatePool.Projection.TERRAIN_MATCHING ? Projection.TERRAIN_MATCHING : Projection.RIGID;
		ProcessorChoice choice = processors.map(ProcessorChoice::of).orElse(ProcessorChoice.NONE);
		return new BlueprintPoolElement(new ElementSpec(blueprint, palette.orElse(null), sx, sy, sz, js, choice, p),
				processors.orElse(null), source.orElse(null), pool.orElse(null));
	}

	public ElementSpec spec() { return spec; }

	public Identifier processorList() { return processorList; }

	public Identifier source() { return source; }

	public Identifier pool() { return pool; }

	private List<BlockProcessor> blockProcessors() {
		List<BlockProcessor> p = blockProcessors;
		if (p == null) {
			InjectionPlan plan = source == null ? null : InjectionRegistry.global().find(source);
			p = plan == null ? List.of() : plan.processorsFor(spec);
			blockProcessors = p;
		}
		return p;
	}

	private Condition condition() {
		Optional<Condition> c = condition;
		if (c == null) {
			InjectionPlan plan = source == null ? null : InjectionRegistry.global().find(source);
			c = Optional.ofNullable(plan == null ? null : plan.conditionFor(spec));
			condition = c;
		}
		return c.orElse(null);
	}

	static Rot rot(Rotation rotation) {
		return switch (rotation) {
			case NONE -> Rot.NONE;
			case CLOCKWISE_90 -> Rot.CW_90;
			case CLOCKWISE_180 -> Rot.CW_180;
			case COUNTERCLOCKWISE_90 -> Rot.CCW_90;
		};
	}

	static Direction direction(Facing f) {
		return switch (f) {
			case NORTH -> Direction.NORTH;
			case SOUTH -> Direction.SOUTH;
			case EAST -> Direction.EAST;
			case WEST -> Direction.WEST;
			case UP -> Direction.UP;
			case DOWN -> Direction.DOWN;
		};
	}

	@Override
	public Vec3i getSize(StructureTemplateManager manager, Rotation rotation) {
		Rot r = rot(rotation);
		return new Vec3i(JigsawLayout.sizeX(spec, r), spec.sizeY(), JigsawLayout.sizeZ(spec, r));
	}

	@Override
	public List<StructureTemplate.JigsawBlockInfo> getShuffledJigsawBlocks(StructureTemplateManager manager, BlockPos pos, Rotation rotation, RandomSource random) {
		List<StructureTemplate.JigsawBlockInfo> out = new ArrayList<>();
		for (JigsawLayout.Placed p : layouts[rot(rotation).ordinal()]) {
			JigsawSpec j = p.spec();
			out.add(new StructureTemplate.JigsawBlockInfo(
					pos.offset(p.x(), p.y(), p.z()),
					Blocks.JIGSAW.defaultBlockState().setValue(JigsawBlock.ORIENTATION, FrontAndTop.fromFrontAndTop(direction(p.front()), direction(p.top()))),
					j.rollable() ? JigsawBlockEntity.JointType.ROLLABLE : JigsawBlockEntity.JointType.ALIGNED,
					j.name(), ResourceKey.create(Registries.TEMPLATE_POOL, j.pool()), j.target(),
					j.placementPriority(), j.selectionPriority()));
		}
		for (int i = out.size() - 1; i > 0; i--) {
			int k = random.nextInt(i + 1);
			StructureTemplate.JigsawBlockInfo t = out.get(i);
			out.set(i, out.get(k));
			out.set(k, t);
		}
		out.sort((a, b) -> Integer.compare(b.selectionPriority(), a.selectionPriority()));
		return out;
	}

	@Override
	public BoundingBox getBoundingBox(StructureTemplateManager manager, BlockPos pos, Rotation rotation) {
		Rot r = rot(rotation);
		return new BoundingBox(pos.getX(), pos.getY(), pos.getZ(),
				pos.getX() + JigsawLayout.sizeX(spec, r) - 1, pos.getY() + spec.sizeY() - 1, pos.getZ() + JigsawLayout.sizeZ(spec, r) - 1);
	}

	@Override
	public boolean place(StructureTemplateManager manager, WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
						 BlockPos pos, BlockPos pivot, Rotation rotation, BoundingBox box, RandomSource random, LiquidSettings liquidSettings,
						 boolean keepJigsaws) {
		Blueprint bp = BlueprintRegistry.get(spec.blueprintId()).orElse(null);
		if (bp == null) {
			warnOnce("missing:" + spec.blueprintId(), "Skipping injected blueprint piece {} at {}: the blueprint is not registered (mod removed?). "
					+ "The piece keeps its data and will generate again if the blueprint returns.", spec.blueprintId(), pos.toShortString());
			return true;
		}
		Rot rot0 = rot(rotation);
		Condition cond = condition();
		if (cond != null) {
			int cx = pos.getX() + JigsawLayout.sizeX(spec, rot0) / 2, cz = pos.getZ() + JigsawLayout.sizeZ(spec, rot0) / 2;
			Conditions.Result r = Conditions.evaluate(cond, McFacts.placement(level, pool, cx, pos.getY(), cz));
			if (r == Conditions.Result.FALSE) {
				SkLog.debug(() -> "Injected piece " + spec.blueprintId() + " at " + pos.toShortString() + " skipped: condition false (" + cond.describe() + ")");
				return true;
			}
		}
		Palette palette = null;
		if (spec.paletteId() != null) {
			palette = Palette.byId(spec.paletteId());
			if (palette == null) warnOnce("palette:" + spec.paletteId(), "Unknown palette {} for injected blueprint {}; using its default palette", spec.paletteId(), spec.blueprintId());
		}
		Rot rot = rot(rotation);
		long seed = SkRandom.hash(level.getSeed() ^ spec.blueprintId().toString().hashCode(), pos.getX(), pos.getY(), pos.getZ(), rot.ordinal());
		BakedBlueprint baked;
		try {
			baked = bp.bake(seed, palette, rot, Mirror.NONE);
		} catch (BlueprintException e) {
			warnOnce("broken:" + spec.blueprintId(), "Skipping injected blueprint piece {} at {}: {}", spec.blueprintId(), pos.toShortString(), e.getMessage());
			return true;
		}
		if (bp.sizeX() != spec.sizeX() || bp.sizeY() != spec.sizeY() || bp.sizeZ() != spec.sizeZ()) {
			warnOnce("size:" + spec.blueprintId(), "Blueprint {} changed size since this piece was generated ({}x{}x{} -> {}x{}x{}); it stays clipped to the old footprint",
					spec.blueprintId(), spec.sizeX(), spec.sizeY(), spec.sizeZ(), bp.sizeX(), bp.sizeY(), bp.sizeZ());
		}

		Box chunk = new Box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
		Box columns = new Box(pos.getX(), box.minY(), pos.getZ(),
				pos.getX() + JigsawLayout.sizeX(spec, rot) - 1, box.maxY(), pos.getZ() + JigsawLayout.sizeZ(spec, rot) - 1);
		Box clip = chunk.intersection(columns);
		if (clip == null) return true;

		McBlockWorld world = new McBlockWorld(level);
		long t0 = System.nanoTime();
		List<StructureProcessor> processors = processors(level);
		List<BlockProcessor> own = blockProcessors();
		if (processors.isEmpty()) {
			BlueprintPlacer.place(ProcessorWorld.wrap(world, own, spec.blueprintId(), seed, pos.getX(), pos.getY(), pos.getZ()), baked, pos.getX(), pos.getY(), pos.getZ(), clip);
		} else {
			ProcessingBlockWorld buffered = new ProcessingBlockWorld(world, pos);
			BlueprintPlacer.place(ProcessorWorld.wrap(buffered, own, spec.blueprintId(), seed, pos.getX(), pos.getY(), pos.getZ()), baked, pos.getX(), pos.getY(), pos.getZ(), clip);
			StructurePlaceSettings settings = new StructurePlaceSettings()
					.setBoundingBox(new BoundingBox(clip.minX(), clip.minY(), clip.minZ(), clip.maxX(), clip.maxY(), clip.maxZ()))
					.setLiquidSettings(liquidSettings);
			for (StructureProcessor p : processors) settings.addProcessor(p);
			buffered.flush(settings);
		}
		SkStats.write(System.nanoTime() - t0);
		Box affected = BlueprintPlacer.affectedBox(baked, pos.getX(), pos.getY(), pos.getZ());
		Box footprint = new Box(columns.minX(), affected.minY(), columns.minZ(), columns.maxX(), affected.maxY(), columns.maxZ()).intersection(affected);
		if (footprint != null) {
			PieceEvents.placed(spec.blueprintId(), PieceSource.POOL_ELEMENT, null, null, pool, pos.getX(), pos.getY(), pos.getZ(), rot, Mirror.NONE, seed,
					footprint, clip, world, level);
		}
		SkLog.debug(() -> "Injected piece " + spec.blueprintId() + " placed at " + pos.toShortString() + " rot " + rot + " chunk box " + clip);
		if (WARNED.add("placed:" + spec.blueprintId())) {
			SkLog.info("Injected blueprint {} generated at {} (rotation {}, from {})", spec.blueprintId(), pos.toShortString(), rot,
					source != null ? source : "a data pack");
		}
		return true;
	}

	private List<StructureProcessor> processors(WorldGenLevel level) {
		if (processorList == null) return List.of();
		ResourceKey<net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList> key =
				ResourceKey.create(Registries.PROCESSOR_LIST, processorList);
		var holder = level.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST).get(key);
		if (holder.isEmpty()) {
			warnOnce("proc:" + processorList, "Unknown processor list {} for injected blueprint {}; placing without processors", processorList, spec.blueprintId());
			return List.of();
		}
		return holder.get().value().list();
	}

	@Override
	public StructurePoolElementType<?> getType() {
		return SkPieceTypes.blueprintElement();
	}

	@Override
	public String toString() {
		return "StructureKit[" + spec.describe() + (processorList != null ? " (" + processorList + ")" : "")
				+ (source != null ? " from " + source : "") + "]";
	}

	private static void warnOnce(String key, String message, Object... args) {
		if (WARNED.add(key)) SkLog.warn(message, args);
	}
}
