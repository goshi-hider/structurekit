package dev.goshi.structurekit.api.attach;

import java.util.List;

public sealed interface Anchor {
	record Piece(List<String> pieceTypes, int yOffset, boolean throughWall) implements Anchor {
		public Piece {
			pieceTypes = List.copyOf(pieceTypes);
		}
	}

	record Outside(int gap, boolean onSurface) implements Anchor {}

	record OnTop() implements Anchor {}

	static Anchor piece(String... pieceTypes) {
		return new Piece(List.of(pieceTypes), 0, true);
	}

	static Anchor pieceAt(int yOffset, String... pieceTypes) {
		return new Piece(List.of(pieceTypes), yOffset, true);
	}

	static Anchor openPiece(int yOffset, String... pieceTypes) {
		return new Piece(List.of(pieceTypes), yOffset, false);
	}

	static Anchor besideOnSurface(int gap) {
		return new Outside(gap, true);
	}

	static Anchor besideAtBase(int gap) {
		return new Outside(gap, false);
	}

	static Anchor onTop() {
		return new OnTop();
	}
}
