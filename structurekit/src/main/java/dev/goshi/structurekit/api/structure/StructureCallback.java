package dev.goshi.structurekit.api.structure;

@FunctionalInterface
public interface StructureCallback {
	void afterStructure(StructureContext ctx);
}
