package dev.goshi.structurekit.api.structure;

import dev.goshi.structurekit.api.blueprint.LootRef;
import net.minecraft.resources.Identifier;

@FunctionalInterface
public interface LootHook {
	LootRef apply(Identifier blueprintId, LootRef current);

	static LootHook replace(LootRef from, LootRef to) {
		return (bp, current) -> current.equals(from) ? to : current;
	}

	static LootHook all(LootRef table) {
		return (bp, current) -> table;
	}
}
