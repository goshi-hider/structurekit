package dev.goshi.structurekit.api.attach;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.condition.Condition;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.api.processor.BlockProcessor;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.attach.AttachmentRegistry;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class AttachmentBuilder {
	private final Identifier id;
	private final List<Identifier> structures = new ArrayList<>();
	private final List<Identifier> structureTags = new ArrayList<>();
	private final List<Attachment.Option> options = new ArrayList<>();
	private final List<BlockProcessor> processors = new ArrayList<>();
	private Anchor anchor = Anchor.besideOnSurface(2);
	private double chance = 1.0;
	private int min = 1, max = 1, attempts = 16, priority;
	private Condition condition;
	private Palette palette;

	public AttachmentBuilder(Identifier id) {
		if (id == null) throw new AttachmentException("An attachment needs an id");
		this.id = id;
	}

	public AttachmentBuilder to(Identifier... structureIds) {
		structures.addAll(Arrays.asList(structureIds));
		return this;
	}

	public AttachmentBuilder to(List<Identifier> structureIds) {
		structures.addAll(structureIds);
		return this;
	}

	public AttachmentBuilder toTag(Identifier... tags) {
		structureTags.addAll(Arrays.asList(tags));
		return this;
	}

	public AttachmentBuilder add(Blueprint blueprint, int weight) {
		options.add(new Attachment.Option(blueprint, weight));
		return this;
	}

	public AttachmentBuilder anchor(Anchor anchor) {
		this.anchor = anchor;
		return this;
	}

	public AttachmentBuilder chance(double chance) {
		this.chance = chance;
		return this;
	}

	public AttachmentBuilder count(int min, int max) {
		this.min = min;
		this.max = max;
		return this;
	}

	public AttachmentBuilder attempts(int attempts) {
		this.attempts = attempts;
		return this;
	}

	public AttachmentBuilder priority(int priority) {
		this.priority = priority;
		return this;
	}

	public AttachmentBuilder when(Condition condition) {
		if (condition == null) throw fail("when", "condition must not be null");
		this.condition = this.condition == null ? condition : Conditions.allOf(this.condition, condition);
		return this;
	}

	public AttachmentBuilder palette(Palette palette) {
		this.palette = palette;
		return this;
	}

	public AttachmentBuilder processors(BlockProcessor... processors) {
		for (BlockProcessor p : processors) {
			if (p == null) throw fail("processors", "contains null");
			this.processors.add(p);
		}
		return this;
	}

	public Attachment register() {
		Attachment a = validate(BlueprintRegistry.global());
		try {
			AttachmentRegistry.global().add(a);
		} catch (IllegalStateException e) {
			throw fail("id", e.getMessage());
		}
		return a;
	}

	Attachment validate(BlueprintRegistry blueprints) {
		if (structures.isEmpty() && structureTags.isEmpty()) throw fail("to", "no target: call to(...) or toTag(...)");
		for (Identifier s : structures) if (s == null) throw fail("to", "contains null");
		for (Identifier t : structureTags) if (t == null) throw fail("toTag", "contains null");
		if (options.isEmpty()) throw fail("blueprints", "none: call add(blueprint, weight)");
		for (Attachment.Option o : options) {
			if (o.blueprint() == null) throw fail("blueprints", "contains null");
			if (o.weight() < 1) throw fail("blueprints", o.blueprint().id() + ": weight must be at least 1, got " + o.weight());
			if (blueprints.find(o.blueprint().id()).orElse(null) != o.blueprint()) {
				throw fail("blueprints", "blueprint " + o.blueprint().id() + " is not registered (call StructureKit.registerBlueprint first)");
			}
			if (palette != null && !o.blueprint().allowsPalette(palette)) throw fail("palette", palette.id() + " is not allowed by blueprint " + o.blueprint().id());
			if (Math.max(o.blueprint().sizeX(), o.blueprint().sizeZ()) > 96) {
				throw fail("blueprints", o.blueprint().id() + " is " + o.blueprint().sizeX() + "x" + o.blueprint().sizeZ() + "; attachments may be at most 96 wide");
			}
		}
		if (anchor == null) throw fail("anchor", "must not be null");
		switch (anchor) {
			case Anchor.Piece p -> {
				if (p.yOffset() < -64 || p.yOffset() > 64) throw fail("anchor", "yOffset must be in -64..64, got " + p.yOffset());
				for (String t : p.pieceTypes()) {
					if (t == null || Identifier.tryParse(t) == null) throw fail("anchor", "invalid piece type id '" + t + "'");
				}
			}
			case Anchor.Outside o -> {
				if (o.gap() < 0 || o.gap() > 64) throw fail("anchor", "gap must be in 0..64, got " + o.gap());
			}
			case Anchor.OnTop t -> {
			}
		}
		if (!(chance > 0 && chance <= 1)) throw fail("chance", "must be in (0, 1], got " + chance);
		if (min < 0 || max < min || max > 16) throw fail("count", "needs 0 <= min <= max <= 16, got " + min + ".." + max);
		if (attempts < 1 || attempts > 256) throw fail("attempts", "must be in 1..256, got " + attempts);
		return new Attachment(id, structures, structureTags, options, anchor, chance, min, max, attempts, condition, palette, processors, priority);
	}

	private AttachmentException fail(String field, String message) {
		return new AttachmentException("Attachment " + id + ": " + field + ": " + message);
	}
}
