package dev.goshi.structurekit.api.blueprint;

public enum Rot {
	NONE(0),
	CW_90(1),
	CW_180(2),
	CCW_90(3);

	private final int turns;

	Rot(int turns) {
		this.turns = turns;
	}

	public int quarterTurns() {
		return turns;
	}

	public boolean swapsAxes() {
		return (turns & 1) == 1;
	}

	public static Rot fromQuarterTurns(int turns) {
		return values()[((turns % 4) + 4) % 4];
	}

	public Rot then(Rot other) {
		return fromQuarterTurns(turns + other.turns);
	}

	public Rot inverse() {
		return fromQuarterTurns(-turns);
	}
}
