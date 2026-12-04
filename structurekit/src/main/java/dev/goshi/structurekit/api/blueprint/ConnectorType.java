package dev.goshi.structurekit.api.blueprint;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public record ConnectorType(String id) {
	public static final ConnectorType CORRIDOR = new ConnectorType("corridor");
	public static final ConnectorType DOOR = new ConnectorType("door");
	public static final ConnectorType BRIDGE = new ConnectorType("bridge");
	public static final ConnectorType STAIRS = new ConnectorType("stairs");

	private static final Set<String> ALLOWED_PAIRS = ConcurrentHashMap.newKeySet();

	public static ConnectorType of(String id) { return new ConnectorType(id); }

	public static void allowPair(ConnectorType a, ConnectorType b) {
		ALLOWED_PAIRS.add(pairKey(a, b));
	}

	public boolean compatibleWith(ConnectorType other) {
		return equals(other) || ALLOWED_PAIRS.contains(pairKey(this, other));
	}

	private static String pairKey(ConnectorType a, ConnectorType b) {
		return a.id.compareTo(b.id) <= 0 ? a.id + "|" + b.id : b.id + "|" + a.id;
	}
}
