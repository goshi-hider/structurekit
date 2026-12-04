package dev.goshi.structurekit.api.condition;

public enum Difficulty {
	PEACEFUL,
	EASY,
	NORMAL,
	HARD;

	public boolean atLeast(Difficulty other) {
		return ordinal() >= other.ordinal();
	}
}
