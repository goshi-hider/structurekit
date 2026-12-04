package dev.goshi.structurekit.api.blueprint;

public record Connector(String name, ConnectorType type, int x, int y, int z, Facing facing, int width, int height) {
	public Connector {
		if (width < 1 || height < 1) throw new BlueprintException("Connector '" + name + "' needs width and height >= 1");
		if (!facing.horizontal()) throw new BlueprintException("Connector '" + name + "' must face horizontally");
	}
}
