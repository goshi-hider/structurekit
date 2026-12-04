package dev.goshi.structurekit.api.blueprint;

public record TerrainOptions(Role foundation, int foundationMaxDepth, int clearExtraHeight, int buryDepth, LiquidMode liquid) {
	public static final TerrainOptions NONE = new TerrainOptions(null, 0, -1, 0, LiquidMode.OVERWRITE);

	public TerrainOptions {
		if (foundationMaxDepth < 0 || buryDepth < 0) throw new BlueprintException("Terrain depths must not be negative");
		if (foundation != null && foundationMaxDepth == 0) throw new BlueprintException("A foundation needs a maximum depth > 0");
		if (clearExtraHeight < -1) throw new BlueprintException("clearExtraHeight must be >= -1");
	}
}
