package dev.goshi.structurekit.api.structure;

import dev.goshi.structurekit.api.blueprint.Box;

import java.util.List;

public interface StructureContext extends GenerationCallbackContext {
	Box structureBounds();

	List<PlacedPiece> pieces();
}
