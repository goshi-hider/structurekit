package dev.goshi.structurekit.api.inject;

import net.minecraft.resources.Identifier;

public record ProcessorChoice(Mode mode, Identifier id) {
	public enum Mode {
		NONE,
		INHERIT,
		EXPLICIT
	}

	public static final ProcessorChoice NONE = new ProcessorChoice(Mode.NONE, null);
	public static final ProcessorChoice INHERIT = new ProcessorChoice(Mode.INHERIT, null);

	public ProcessorChoice {
		if (mode == null || (mode == Mode.EXPLICIT) != (id != null)) throw new InjectionException("ProcessorChoice: an id is required exactly for EXPLICIT");
	}

	public static ProcessorChoice of(Identifier id) {
		return new ProcessorChoice(Mode.EXPLICIT, id);
	}
}
