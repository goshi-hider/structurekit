package dev.goshi.structurekit.api.structure;

public interface PieceContext extends GenerationCallbackContext {
	PlacedPiece piece();

	int index();
}
