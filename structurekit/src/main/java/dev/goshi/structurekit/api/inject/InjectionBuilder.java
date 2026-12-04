package dev.goshi.structurekit.api.inject;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Connector;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.condition.Condition;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.inject.ElementSpec;
import dev.goshi.structurekit.internal.inject.InjectionPlan;
import dev.goshi.structurekit.internal.inject.InjectionRegistry;
import dev.goshi.structurekit.internal.inject.JigsawLayout;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class InjectionBuilder {
	private record AddDef(Blueprint blueprint, int weight, EntryOptions options) {}
	private sealed interface OpDef permits RemoveDef, WeightDef, ReplaceDef {}
	private record RemoveDef(Identifier location) implements OpDef {}
	private record WeightDef(Identifier location, int weight) implements OpDef {}
	private record ReplaceDef(Identifier location, Blueprint blueprint, int weight, EntryOptions options) implements OpDef {}

	private final Identifier id;
	private final List<PoolTarget> targets = new ArrayList<>();
	private final List<AddDef> adds = new ArrayList<>();
	private final List<OpDef> ops = new ArrayList<>();
	private int priority;
	private Condition condition;

	public InjectionBuilder(Identifier id) {
		if (id == null) throw new InjectionException("An injection needs an id");
		this.id = id;
	}

	public InjectionBuilder into(PoolTarget... targets) {
		return into(Arrays.asList(targets));
	}

	public InjectionBuilder into(Collection<PoolTarget> targets) {
		for (PoolTarget t : targets) {
			if (t == null) throw new InjectionException("Injection " + id + ": null pool target");
			this.targets.add(t);
		}
		return this;
	}

	public InjectionBuilder priority(int priority) {
		this.priority = priority;
		return this;
	}

	public InjectionBuilder when(Condition condition) {
		if (condition == null) throw new InjectionException("Injection " + id + ": when(null)");
		this.condition = this.condition == null ? condition : Conditions.allOf(this.condition, condition);
		return this;
	}

	public InjectionBuilder add(Blueprint blueprint, int weight) {
		return add(blueprint, weight, o -> {
		});
	}

	public InjectionBuilder add(Blueprint blueprint, int weight, Consumer<EntryOptions> options) {
		EntryOptions o = new EntryOptions();
		options.accept(o);
		adds.add(new AddDef(blueprint, weight, o));
		return this;
	}

	public InjectionBuilder removeTemplates(Identifier... locations) {
		for (Identifier l : locations) ops.add(new RemoveDef(l));
		return this;
	}

	public InjectionBuilder setTemplateWeight(Identifier location, int weight) {
		ops.add(new WeightDef(location, weight));
		return this;
	}

	public InjectionBuilder replaceTemplate(Identifier location, Blueprint blueprint) {
		return replaceTemplate(location, blueprint, o -> {
		});
	}

	public InjectionBuilder replaceTemplate(Identifier location, Blueprint blueprint, Consumer<EntryOptions> options) {
		EntryOptions o = new EntryOptions();
		options.accept(o);
		ops.add(new ReplaceDef(location, blueprint, 0, o));
		return this;
	}

	public Injection register() {
		InjectionPlan plan = plan(BlueprintRegistry.global());
		InjectionRegistry.global().add(plan);
		return new Injection(plan);
	}

	InjectionPlan plan(BlueprintRegistry blueprints) {
		if (targets.isEmpty()) throw fail("has no target pools; call into(...)");
		if (adds.isEmpty() && ops.isEmpty()) throw fail("adds nothing and changes nothing");

		Map<Identifier, List<InjectionPlan.Add>> addMap = new LinkedHashMap<>();
		Map<Identifier, List<InjectionPlan.PoolOp>> opMap = new LinkedHashMap<>();
		List<String> notes = new ArrayList<>();

		for (PoolTarget target : targets) {
			for (OpDef op : ops) {
				InjectionPlan.PoolOp made = switch (op) {
					case RemoveDef r -> new InjectionPlan.Remove(r.location());
					case WeightDef w -> new InjectionPlan.SetWeight(w.location(), checkWeight(w.weight(), "setTemplateWeight(" + w.location() + ")"));
					case ReplaceDef r -> {
						ElementSpec spec = spec(r.blueprint(), r.options(), target, blueprints, notes);
						yield spec == null ? null : new InjectionPlan.Replace(r.location(), spec, r.weight(), combine(r.options().condition), r.options().blockProcessors);
					}
				};
				if (made != null) opMap.computeIfAbsent(target.pool(), k -> new ArrayList<>()).add(made);
			}
			for (AddDef a : adds) {
				int weight = checkWeight(a.weight(), "add(" + (a.blueprint() == null ? "null" : a.blueprint().id()) + ")");
				ElementSpec spec = spec(a.blueprint(), a.options(), target, blueprints, notes);
				if (spec != null) addMap.computeIfAbsent(target.pool(), k -> new ArrayList<>()).add(new InjectionPlan.Add(spec, weight, combine(a.options().condition), a.options().blockProcessors));
			}
		}
		return new InjectionPlan(id, priority, condition, addMap, opMap, notes);
	}

	private Condition combine(Condition entry) {
		if (condition == null) return entry;
		return entry == null ? condition : Conditions.allOf(condition, entry);
	}

	private ElementSpec spec(Blueprint bp, EntryOptions o, PoolTarget target, BlueprintRegistry blueprints, List<String> notes) {
		if (bp == null) throw fail("adds a null blueprint");
		if (blueprints.find(bp.id()).orElse(null) != bp) {
			throw fail("uses blueprint " + bp.id() + ", which is not registered (call StructureKit.registerBlueprint first: "
					+ "saved pieces look blueprints up by id)");
		}

		Palette palette;
		if (o.palette != null) {
			if (!bp.allowsPalette(o.palette)) throw fail("sets palette " + o.palette.id() + ", which blueprint " + bp.id() + " does not allow");
			palette = o.palette;
		} else if (target.palette() != null && !bp.allowsPalette(target.palette())) {
			notes.add("skipped " + target.pool() + ": blueprint " + bp.id() + " does not allow its palette " + target.palette().id());
			return null;
		} else {
			palette = target.palette();
		}
		Identifier paletteId = palette == null || palette.equals(bp.defaultPalette()) ? null : palette.id();

		Identifier name = o.jigsawName != null ? o.jigsawName : target.jigsawName();
		JigsawSpec attach;
		if (o.attachAt != null) {
			attach = o.attachAt.withName(name, name);
		} else if (o.connector != null || target.defaultAttach() == PoolTarget.DefaultAttach.FIRST_CONNECTOR) {
			Connector c = connector(bp, o.connector);
			int[] cell = JigsawLayout.connectorCell(c);
			attach = JigsawSpec.of(cell[0], cell[1], cell[2], c.facing(), name);
		} else {
			attach = JigsawSpec.of(bp.sizeX() / 2, 0, bp.sizeZ() / 2, Facing.DOWN, name);
		}
		String problem = JigsawLayout.boundaryProblem(attach, bp.sizeX(), bp.sizeY(), bp.sizeZ());
		if (problem != null) {
			throw fail("attaches blueprint " + bp.id() + " with a jigsaw at " + attach.x() + "," + attach.y() + "," + attach.z() + " that " + problem);
		}

		List<JigsawSpec> jigsaws = new ArrayList<>();
		jigsaws.add(attach);
		for (JigsawSpec j : o.extraJigsaws) {
			checkInside(bp, j, "extra jigsaw");
			jigsaws.add(j);
		}
		for (int[] v : o.villagers) {
			JigsawSpec j = JigsawSpec.of(v[0], v[1], v[2], Facing.UP, Pools.BOTTOM);
			checkInside(bp, j, "villagerAt");
			if (target.villagerPool() == null) {
				notes.add("villagerAt ignored for " + target.pool() + ": it has no villager pool");
				continue;
			}
			jigsaws.add(j.withPool(target.villagerPool()));
		}
		if (o.processors == null || o.projection == null) throw fail("has null processors/projection options for " + bp.id());
		return new ElementSpec(bp.id(), paletteId, bp.sizeX(), bp.sizeY(), bp.sizeZ(), jigsaws, o.processors, o.projection);
	}

	private Connector connector(Blueprint bp, String name) {
		if (bp.connectors().isEmpty()) {
			throw fail("attaches blueprint " + bp.id() + " by connector, but it declares none (add .connector(...) or use attachAt)");
		}
		if (name == null) return bp.connectors().get(0);
		for (Connector c : bp.connectors()) if (c.name().equals(name)) return c;
		throw fail("attaches blueprint " + bp.id() + " by connector '" + name + "', which does not exist (has: "
				+ bp.connectors().stream().map(Connector::name).toList() + ")");
	}

	private void checkInside(Blueprint bp, JigsawSpec j, String what) {
		if (j.x() < 0 || j.y() < 0 || j.z() < 0 || j.x() >= bp.sizeX() || j.y() >= bp.sizeY() || j.z() >= bp.sizeZ()) {
			throw fail("has a " + what + " at " + j.x() + "," + j.y() + "," + j.z() + " outside blueprint " + bp.id());
		}
	}

	private int checkWeight(int weight, String where) {
		if (weight < 1 || weight > 150) throw fail(where + ": weight must be 1..150 (vanilla's limit), got " + weight);
		return weight;
	}

	private InjectionException fail(String message) {
		return new InjectionException("Injection " + id + " " + message);
	}
}
