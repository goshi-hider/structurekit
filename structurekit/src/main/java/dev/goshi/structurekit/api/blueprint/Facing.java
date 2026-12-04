package dev.goshi.structurekit.api.blueprint;

public enum Facing {
	NORTH(0, 0, -1),
	EAST(1, 0, 0),
	SOUTH(0, 0, 1),
	WEST(-1, 0, 0),
	UP(0, 1, 0),
	DOWN(0, -1, 0);

	public enum Axis {
		X,
		Y,
		Z
	}

	public static final Facing[] HORIZONTALS = {NORTH, EAST, SOUTH, WEST};

	private final int dx, dy, dz;
	private final String lower;

	Facing(int dx, int dy, int dz) {
		this.dx = dx;
		this.dy = dy;
		this.dz = dz;
		this.lower = name().toLowerCase(java.util.Locale.ROOT);
	}

	public int dx() { return dx; }
	public int dy() { return dy; }
	public int dz() { return dz; }

	public String getName() { return lower; }

	public boolean horizontal() { return this != UP && this != DOWN; }

	public Axis axis() {
		return dx != 0 ? Axis.X : dy != 0 ? Axis.Y : Axis.Z;
	}

	public Facing opposite() {
		return switch (this) {
			case NORTH -> SOUTH;
			case SOUTH -> NORTH;
			case EAST -> WEST;
			case WEST -> EAST;
			case UP -> DOWN;
			case DOWN -> UP;
		};
	}

	public Facing clockwise() {
		return switch (this) {
			case NORTH -> EAST;
			case EAST -> SOUTH;
			case SOUTH -> WEST;
			case WEST -> NORTH;
			default -> this;
		};
	}

	public Facing counterClockwise() {
		return clockwise().clockwise().clockwise();
	}

	public Facing rotate(Rot rot) {
		Facing f = this;
		for (int i = 0; i < rot.quarterTurns(); i++) {
			f = f.clockwise();
		}
		return f;
	}

	public Facing mirror(Mirror mirror) {
		if (mirror == Mirror.LEFT_RIGHT && axis() == Axis.Z) return opposite();
		if (mirror == Mirror.FRONT_BACK && axis() == Axis.X) return opposite();
		return this;
	}

	public static Facing parse(String name) {
		for (Facing f : values()) {
			if (f.lower.equals(name)) return f;
		}
		return null;
	}
}
