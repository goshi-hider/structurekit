package dev.goshi.structurekit.api.inject;

import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Palette;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class EntryOptions {
	String connector;
	JigsawSpec attachAt;
	Identifier jigsawName;
	Palette palette;
	ProcessorChoice processors = ProcessorChoice.INHERIT;
	Projection projection = Projection.RIGID;
	final List<JigsawSpec> extraJigsaws = new ArrayList<>();
	final List<int[]> villagers = new ArrayList<>();
	dev.goshi.structurekit.api.condition.Condition condition;
	final List<dev.goshi.structurekit.api.processor.BlockProcessor> blockProcessors = new ArrayList<>();

	EntryOptions() {
	}

	public EntryOptions when(dev.goshi.structurekit.api.condition.Condition condition) {
		if (condition == null) throw new InjectionException("when(null)");
		this.condition = this.condition == null ? condition : dev.goshi.structurekit.api.condition.Conditions.allOf(this.condition, condition);
		return this;
	}

	public EntryOptions blockProcessors(dev.goshi.structurekit.api.processor.BlockProcessor... processors) {
		for (dev.goshi.structurekit.api.processor.BlockProcessor p : processors) {
			if (p == null) throw new InjectionException("blockProcessors: contains null");
			blockProcessors.add(p);
		}
		return this;
	}

	public EntryOptions attach(String connectorName) {
		this.connector = connectorName;
		this.attachAt = null;
		return this;
	}

	public EntryOptions attachAt(int x, int y, int z, Facing facing) {
		this.attachAt = JigsawSpec.of(x, y, z, facing, Pools.BUILDING_ENTRANCE);
		this.connector = null;
		return this;
	}

	public EntryOptions jigsawName(Identifier name) {
		this.jigsawName = name;
		return this;
	}

	public EntryOptions palette(Palette palette) {
		this.palette = palette;
		return this;
	}

	public EntryOptions processors(ProcessorChoice choice) {
		this.processors = choice;
		return this;
	}

	public EntryOptions noProcessors() {
		return processors(ProcessorChoice.NONE);
	}

	public EntryOptions projection(Projection projection) {
		this.projection = projection;
		return this;
	}

	public EntryOptions jigsaw(JigsawSpec spec) {
		this.extraJigsaws.add(spec);
		return this;
	}

	public EntryOptions villagerAt(int x, int y, int z) {
		this.villagers.add(new int[]{x, y, z});
		return this;
	}
}
