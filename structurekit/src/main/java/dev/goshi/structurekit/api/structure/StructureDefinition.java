package dev.goshi.structurekit.api.structure;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.condition.Condition;
import dev.goshi.structurekit.api.room.Theme;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public final class StructureDefinition {
	public enum LayoutKind {
		BLUEPRINT,
		ARRANGEMENT,
		THEME
	}

	public record SpawnOverride(SpawnArea area, List<SpawnList.Entry> entries) {}

	private final Identifier id;
	private final LayoutKind layoutKind;
	private final Blueprint blueprint;
	private final Arrangement arrangement;
	private final Theme theme;
	private final Palette palette;
	private final boolean randomRotation;
	private final List<Identifier> biomeTags, biomes;
	private final Predicate<BiomeContext> biomeFilter;
	private final Placement placement;
	private final GenStep step;
	private final TerrainAdaptation terrain;
	private final HeightRule height;
	private final boolean avoidWater;
	private final Condition condition;
	private final Map<SpawnGroup, SpawnOverride> spawns;
	private final List<LootHook> lootHooks;
	private final List<dev.goshi.structurekit.api.processor.BlockProcessor> processors;
	private final List<PieceCallback> pieceCallbacks;
	private final List<StructureCallback> structureCallbacks;

	StructureDefinition(StructureBuilder b) {
		this.id = b.id;
		this.layoutKind = b.blueprint != null ? LayoutKind.BLUEPRINT : b.arrangement != null ? LayoutKind.ARRANGEMENT : LayoutKind.THEME;
		this.blueprint = b.blueprint;
		this.arrangement = b.arrangement;
		this.theme = b.theme;
		this.palette = b.palette;
		this.randomRotation = b.randomRotation;
		this.biomeTags = List.copyOf(b.biomeTags);
		this.biomes = List.copyOf(b.biomes);
		this.biomeFilter = b.biomeFilter;
		this.placement = b.placement;
		this.step = b.step;
		this.terrain = b.terrain;
		this.height = b.height;
		this.avoidWater = b.avoidWater;
		this.condition = b.condition;
		this.spawns = Map.copyOf(b.spawns);
		this.lootHooks = List.copyOf(b.lootHooks);
		this.processors = List.copyOf(b.processors);
		this.pieceCallbacks = List.copyOf(b.pieceCallbacks);
		this.structureCallbacks = List.copyOf(b.structureCallbacks);
	}

	public Identifier id() { return id; }
	public LayoutKind layoutKind() { return layoutKind; }
	public Blueprint blueprint() { return blueprint; }
	public Arrangement arrangement() { return arrangement; }
	public Theme theme() { return theme; }
	public Palette palette() { return palette; }
	public boolean randomRotation() { return randomRotation; }
	public List<Identifier> biomeTags() { return biomeTags; }
	public List<Identifier> biomes() { return biomes; }
	public Predicate<BiomeContext> biomeFilter() { return biomeFilter; }
	public Placement placement() { return placement; }
	public GenStep step() { return step; }
	public TerrainAdaptation terrain() { return terrain; }
	public HeightRule height() { return height; }
	public boolean avoidWater() { return avoidWater; }
	public Condition condition() { return condition; }
	public Map<SpawnGroup, SpawnOverride> spawns() { return spawns; }
	public List<LootHook> lootHooks() { return lootHooks; }

	public List<dev.goshi.structurekit.api.processor.BlockProcessor> processors() { return processors; }
	public List<PieceCallback> pieceCallbacks() { return pieceCallbacks; }
	public List<StructureCallback> structureCallbacks() { return structureCallbacks; }

	public List<String> describe() {
		List<String> out = new ArrayList<>();
		out.add(id + ": " + switch (layoutKind) {
			case BLUEPRINT -> "blueprint " + blueprint.id();
			case ARRANGEMENT -> "arrangement of " + arrangement.parts().size() + " blueprint(s)";
			case THEME -> "theme " + theme.id();
		});
		out.add("  biomes: " + (biomeTags.isEmpty() ? "" : "tags " + biomeTags + " ") + (biomes.isEmpty() ? "" : "ids " + biomes + " ")
				+ (biomeFilter != null ? "+ filter" : ""));
		out.add("  placement: " + placement + ", step " + step + ", terrain " + terrain + ", height " + height + (avoidWater ? ", avoids water" : ""));
		if (condition != null) out.add("  when: " + condition.describe());
		for (Map.Entry<SpawnGroup, SpawnOverride> e : spawns.entrySet()) out.add("  spawns " + e.getKey() + " (" + e.getValue().area() + "): " + e.getValue().entries());
		if (!lootHooks.isEmpty() || !pieceCallbacks.isEmpty() || !structureCallbacks.isEmpty()) {
			out.add("  hooks: " + lootHooks.size() + " loot, " + pieceCallbacks.size() + " piece, " + structureCallbacks.size() + " structure");
		}
		if (!processors.isEmpty()) {
			StringBuilder sb = new StringBuilder("  processors:");
			for (dev.goshi.structurekit.api.processor.BlockProcessor p : processors) sb.append(' ').append(p.describe()).append(';');
			out.add(sb.toString());
		}
		return out;
	}
}
