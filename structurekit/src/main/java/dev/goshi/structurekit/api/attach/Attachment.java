package dev.goshi.structurekit.api.attach;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.condition.Condition;
import dev.goshi.structurekit.api.processor.BlockProcessor;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public record Attachment(Identifier id, List<Identifier> structures, List<Identifier> structureTags, List<Option> options, Anchor anchor,
						 double chance, int min, int max, int attempts, Condition condition, Palette palette, List<BlockProcessor> processors,
						 int priority) {
	public record Option(Blueprint blueprint, int weight) {}

	public Attachment {
		structures = List.copyOf(structures);
		structureTags = List.copyOf(structureTags);
		options = List.copyOf(options);
		processors = List.copyOf(processors);
	}

	public List<String> describe() {
		List<String> out = new ArrayList<>();
		out.add(id + " (priority " + priority + ")");
		List<String> targets = new ArrayList<>();
		for (Identifier s : structures) targets.add(s.toString());
		for (Identifier t : structureTags) targets.add("#" + t);
		out.add("  to: " + String.join(", ", targets));
		StringBuilder sb = new StringBuilder("  blueprints:");
		for (Option o : options) sb.append(' ').append(o.blueprint().id()).append(" *").append(o.weight());
		out.add(sb.toString());
		out.add("  anchor: " + anchor + ", chance " + chance + ", count " + min + ".." + max + ", " + attempts + " attempt(s) each");
		if (condition != null) out.add("  when: " + condition.describe());
		if (palette != null) out.add("  palette: " + palette.id());
		if (!processors.isEmpty()) {
			StringBuilder p = new StringBuilder("  processors:");
			for (BlockProcessor bp : processors) p.append(' ').append(bp.describe()).append(';');
			out.add(p.toString());
		}
		return out;
	}
}
