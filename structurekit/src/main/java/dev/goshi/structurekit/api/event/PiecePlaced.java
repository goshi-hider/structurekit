package dev.goshi.structurekit.api.event;

@FunctionalInterface
public interface PiecePlaced {
	void onPiecePlaced(PiecePlacedContext ctx);
}
