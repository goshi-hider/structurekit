package dev.goshi.structurekit.api.structure;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.condition.Condition;
import dev.goshi.structurekit.api.processor.BlockProcessor;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.api.room.Room;
import dev.goshi.structurekit.api.room.Theme;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.room.ThemeRegistry;
import dev.goshi.structurekit.internal.structure.StructureRegistry;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class StructureBuilder {
	public static final int MAX_EXTENT = 224;

	final Identifier id;
	Blueprint blueprint;
	Arrangement arrangement;
	Theme theme;
	Palette palette;
	boolean randomRotation = true;
	final List<Identifier> biomeTags = new ArrayList<>();
	final List<Identifier> biomes = new ArrayList<>();
	Predicate<BiomeContext> biomeFilter;
	Placement placement = Placement.randomSpread(32, 8);
	GenStep step = GenStep.SURFACE_STRUCTURES;
	TerrainAdaptation terrain = TerrainAdaptation.NONE;
	HeightRule height = HeightRule.surface();
	boolean avoidWater;
	Condition condition;
	final Map<SpawnGroup, StructureDefinition.SpawnOverride> spawns = new EnumMap<>(SpawnGroup.class);
	final List<LootHook> lootHooks = new ArrayList<>();
	final List<BlockProcessor> processors = new ArrayList<>();
	final List<PieceCallback> pieceCallbacks = new ArrayList<>();
	final List<StructureCallback> structureCallbacks = new ArrayList<>();
	private int layouts;

	public StructureBuilder(Identifier id) {
		if (id == null) throw new StructureException("A structure needs an id");
		this.id = id;
	}

	public StructureBuilder blueprint(Blueprint blueprint) {
		this.blueprint = blueprint;
		layouts++;
		return this;
	}

	public StructureBuilder arrangement(Arrangement arrangement) {
		this.arrangement = arrangement;
		layouts++;
		return this;
	}

	public StructureBuilder theme(Theme theme) {
		this.theme = theme;
		layouts++;
		return this;
	}

	public StructureBuilder palette(Palette palette) {
		this.palette = palette;
		return this;
	}

	public StructureBuilder randomRotation(boolean random) {
		this.randomRotation = random;
		return this;
	}

	public StructureBuilder biomeTags(Identifier... tags) {
		biomeTags.addAll(Arrays.asList(tags));
		return this;
	}

	public StructureBuilder biomes(Identifier... ids) {
		biomes.addAll(Arrays.asList(ids));
		return this;
	}

	public StructureBuilder biomeFilter(Predicate<BiomeContext> filter) {
		this.biomeFilter = filter;
		return this;
	}

	public StructureBuilder placement(Placement placement) {
		this.placement = placement;
		return this;
	}

	public StructureBuilder step(GenStep step) {
		this.step = step;
		return this;
	}

	public StructureBuilder terrain(TerrainAdaptation terrain) {
		this.terrain = terrain;
		return this;
	}

	public StructureBuilder height(HeightRule height) {
		this.height = height;
		return this;
	}

	public StructureBuilder avoidWater() {
		this.avoidWater = true;
		return this;
	}

	public StructureBuilder dimensions(Identifier... dimensions) {
		return when(Conditions.dimension(dimensions));
	}

	public StructureBuilder when(Condition condition) {
		if (condition == null) throw fail("when", "condition must not be null");
		this.condition = this.condition == null ? condition : Conditions.allOf(this.condition, condition);
		return this;
	}

	public StructureBuilder spawns(SpawnGroup group, SpawnArea area, Consumer<SpawnList> list) {
		if (group == null || area == null || list == null) throw fail("spawns", "group, area and list must not be null");
		SpawnList l = new SpawnList();
		list.accept(l);
		spawns.put(group, new StructureDefinition.SpawnOverride(area, l.entries()));
		return this;
	}

	public StructureBuilder loot(LootHook hook) {
		if (hook == null) throw fail("loot", "hook must not be null");
		lootHooks.add(hook);
		return this;
	}

	public StructureBuilder processors(BlockProcessor... processors) {
		for (BlockProcessor p : processors) {
			if (p == null) throw fail("processors", "contains null");
			this.processors.add(p);
		}
		return this;
	}

	public StructureBuilder clearBiomes() {
		biomeTags.clear();
		biomes.clear();
		biomeFilter = null;
		return this;
	}

	public StructureBuilder clearSpawns() {
		spawns.clear();
		return this;
	}

	public StructureBuilder afterPiece(PieceCallback callback) {
		if (callback == null) throw fail("afterPiece", "callback must not be null");
		pieceCallbacks.add(callback);
		return this;
	}

	public StructureBuilder afterStructure(StructureCallback callback) {
		if (callback == null) throw fail("afterStructure", "callback must not be null");
		structureCallbacks.add(callback);
		return this;
	}

	public StructureDefinition register() {
		StructureDefinition def = validate(BlueprintRegistry.global());
		if (theme != null) {
			try {
				ThemeRegistry.global().add(theme);
			} catch (IllegalStateException e) {
				throw fail("theme", e.getMessage());
			}
		}
		StructureRegistry.global().add(def);
		return def;
	}

	StructureDefinition validate(BlueprintRegistry blueprints) {
		if (layouts == 0) throw fail("layout", "missing: call blueprint(...), arrangement(...) or theme(...)");
		if (layouts > 1) throw fail("layout", "set more than once: use exactly one of blueprint(...), arrangement(...), theme(...)");
		if (blueprint != null) {
			checkBlueprint("blueprint", blueprint, blueprints);
			checkPalette("palette", blueprint, palette);
			if (Math.max(blueprint.sizeX(), blueprint.sizeZ()) > MAX_EXTENT) {
				throw fail("blueprint", blueprint.id() + " is " + blueprint.sizeX() + "x" + blueprint.sizeZ() + "; a structure may span at most " + MAX_EXTENT + " blocks");
			}
		} else if (arrangement != null) {
			if (arrangement.parts().isEmpty()) throw fail("arrangement", "has no parts");
			int maxX = 0, maxZ = 0;
			for (int i = 0; i < arrangement.parts().size(); i++) {
				Arrangement.Part p = arrangement.parts().get(i);
				String f = "arrangement part " + i;
				if (p.blueprint() == null) throw fail(f, "has a null blueprint");
				checkBlueprint(f, p.blueprint(), blueprints);
				checkPalette(f, p.blueprint(), p.palette() != null ? p.palette() : palette);
				if (p.x() < 0 || p.y() < -256 || p.z() < 0) throw fail(f, "(" + p.blueprint().id() + ") has a negative position " + p.x() + "," + p.y() + "," + p.z());
				int sx = p.rotation().swapsAxes() ? p.blueprint().sizeZ() : p.blueprint().sizeX();
				int sz = p.rotation().swapsAxes() ? p.blueprint().sizeX() : p.blueprint().sizeZ();
				maxX = Math.max(maxX, p.x() + sx);
				maxZ = Math.max(maxZ, p.z() + sz);
			}
			if (Math.max(maxX, maxZ) > MAX_EXTENT) throw fail("arrangement", "spans " + maxX + "x" + maxZ + " blocks; at most " + MAX_EXTENT + " allowed");
		} else {
			List<Room> all = new ArrayList<>(theme.starts());
			all.addAll(theme.rooms());
			for (Room r : all) {
				checkBlueprint("theme " + theme.id() + " room", r.blueprint(), blueprints);
				checkPalette("theme " + theme.id() + " room", r.blueprint(), r.palette() != null ? r.palette() : theme.palette() != null ? theme.palette() : palette);
			}
			for (Blueprint cap : theme.caps()) checkBlueprint("theme " + theme.id() + " cap", cap, blueprints);
		}
		if (biomeTags.isEmpty() && biomes.isEmpty() && biomeFilter == null) {
			throw fail("biomes", "none selected: call biomeTags(...), biomes(...) or biomeFilter(...)");
		}
		for (Identifier t : biomeTags) if (t == null) throw fail("biomeTags", "contains null");
		for (Identifier b : biomes) if (b == null) throw fail("biomes", "contains null");
		if (placement == null) throw fail("placement", "must not be null");
		String p = placement.problem();
		if (p != null) throw fail("placement", p);
		if (step == null) throw fail("step", "must not be null");
		if (terrain == null) throw fail("terrain", "must not be null");
		if (height == null) throw fail("height", "must not be null");
		String h = height.problem();
		if (h != null) throw fail("height", h);
		for (Map.Entry<SpawnGroup, StructureDefinition.SpawnOverride> e : spawns.entrySet()) {
			for (SpawnList.Entry s : e.getValue().entries()) {
				String f = "spawns " + e.getKey();
				if (s.entityId() == null || !s.entityId().matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) throw fail(f, "invalid entity id '" + s.entityId() + "'");
				if (s.weight() < 1) throw fail(f, s.entityId() + ": weight must be at least 1, got " + s.weight());
				if (s.min() < 1 || s.max() < s.min()) throw fail(f, s.entityId() + ": group size needs 1 <= min <= max, got " + s.min() + ".." + s.max());
			}
		}
		return new StructureDefinition(this);
	}

	private void checkBlueprint(String field, Blueprint bp, BlueprintRegistry blueprints) {
		if (bp == null) throw fail(field, "blueprint is null");
		if (blueprints.find(bp.id()).orElse(null) != bp) {
			throw fail(field, "blueprint " + bp.id() + " is not registered (call StructureKit.registerBlueprint first: saved pieces look blueprints up by id)");
		}
	}

	private void checkPalette(String field, Blueprint bp, Palette pal) {
		if (pal != null && !bp.allowsPalette(pal)) throw fail(field, "palette " + pal.id() + " is not allowed by blueprint " + bp.id());
	}

	private StructureException fail(String field, String message) {
		return new StructureException("Structure " + id + ": " + field + ": " + message);
	}
}
