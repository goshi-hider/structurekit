package dev.goshi.structurekit.api.inject;

import dev.goshi.structurekit.api.blueprint.Facing;
import net.minecraft.resources.Identifier;

public record JigsawSpec(int x, int y, int z, Facing facing, Facing top, Identifier name, Identifier target, Identifier pool,
						 boolean rollable, int placementPriority, int selectionPriority) {
	public static final Identifier EMPTY_POOL = Identifier.fromNamespaceAndPath("minecraft", "empty");

	public JigsawSpec {
		if (facing == null || top == null || name == null || target == null || pool == null) {
			throw new InjectionException("JigsawSpec fields must not be null");
		}
		if (facing.horizontal() ? top != Facing.UP : !top.horizontal()) {
			throw new InjectionException("JigsawSpec at " + x + "," + y + "," + z + ": a horizontal jigsaw needs top=UP, a vertical one a horizontal top");
		}
	}

	public static JigsawSpec of(int x, int y, int z, Facing facing, Identifier name) {
		boolean horizontal = facing.horizontal();
		return new JigsawSpec(x, y, z, facing, horizontal ? Facing.UP : Facing.NORTH, name, name, EMPTY_POOL, !horizontal, 0, 0);
	}

	public JigsawSpec withPool(Identifier pool) {
		return new JigsawSpec(x, y, z, facing, top, name, target, pool, rollable, placementPriority, selectionPriority);
	}

	public JigsawSpec withName(Identifier name, Identifier target) {
		return new JigsawSpec(x, y, z, facing, top, name, target, pool, rollable, placementPriority, selectionPriority);
	}

	public JigsawSpec withPriorities(int placementPriority, int selectionPriority) {
		return new JigsawSpec(x, y, z, facing, top, name, target, pool, rollable, placementPriority, selectionPriority);
	}
}
