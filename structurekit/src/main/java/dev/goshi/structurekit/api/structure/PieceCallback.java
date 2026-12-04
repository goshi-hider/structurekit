package dev.goshi.structurekit.api.structure;

@FunctionalInterface
public interface PieceCallback {
	void afterPiece(PieceContext ctx);
}
