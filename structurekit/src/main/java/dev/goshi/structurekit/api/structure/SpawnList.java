package dev.goshi.structurekit.api.structure;

import java.util.ArrayList;
import java.util.List;

public final class SpawnList {
	public record Entry(String entityId, int weight, int min, int max) {}

	private final List<Entry> entries = new ArrayList<>();

	SpawnList() {
	}

	public SpawnList add(String entityId, int weight, int min, int max) {
		String id = entityId == null ? null : entityId.indexOf(':') < 0 ? "minecraft:" + entityId : entityId;
		entries.add(new Entry(id, weight, min, max));
		return this;
	}

	List<Entry> entries() {
		return List.copyOf(entries);
	}
}
