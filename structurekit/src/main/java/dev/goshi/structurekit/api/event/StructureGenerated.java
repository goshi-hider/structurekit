package dev.goshi.structurekit.api.event;

@FunctionalInterface
public interface StructureGenerated {
	void onStructureGenerated(StructureGeneratedContext ctx);
}
