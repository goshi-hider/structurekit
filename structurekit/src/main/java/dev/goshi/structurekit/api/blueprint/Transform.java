package dev.goshi.structurekit.api.blueprint;

record Transform(Rot rot, Mirror mirror, int sx, int sz) {
	int outSizeX() { return rot.swapsAxes() ? sz : sx; }

	int outSizeZ() { return rot.swapsAxes() ? sx : sz; }

	private int mx(int x) { return mirror == Mirror.FRONT_BACK ? sx - 1 - x : x; }

	private int mz(int z) { return mirror == Mirror.LEFT_RIGHT ? sz - 1 - z : z; }

	int mapX(int x, int z) {
		int a = mx(x), b = mz(z);
		return switch (rot) {
			case NONE -> a;
			case CW_90 -> sz - 1 - b;
			case CW_180 -> sx - 1 - a;
			case CCW_90 -> b;
		};
	}

	int mapZ(int x, int z) {
		int a = mx(x), b = mz(z);
		return switch (rot) {
			case NONE -> b;
			case CW_90 -> a;
			case CW_180 -> sz - 1 - b;
			case CCW_90 -> sx - 1 - a;
		};
	}

	double mapXc(double x, double z) {
		double a = mirror == Mirror.FRONT_BACK ? sx - x : x;
		double b = mirror == Mirror.LEFT_RIGHT ? sz - z : z;
		return switch (rot) {
			case NONE -> a;
			case CW_90 -> sz - b;
			case CW_180 -> sx - a;
			case CCW_90 -> b;
		};
	}

	double mapZc(double x, double z) {
		double a = mirror == Mirror.FRONT_BACK ? sx - x : x;
		double b = mirror == Mirror.LEFT_RIGHT ? sz - z : z;
		return switch (rot) {
			case NONE -> b;
			case CW_90 -> a;
			case CW_180 -> sz - b;
			case CCW_90 -> sx - a;
		};
	}

	float mapYaw(float yaw) {
		float y = yaw;
		if (mirror == Mirror.LEFT_RIGHT) y = 180f - y;
		else if (mirror == Mirror.FRONT_BACK) y = -y;
		y += rot.quarterTurns() * 90f;
		y %= 360f;
		return y < 0 ? y + 360f : y;
	}
}
