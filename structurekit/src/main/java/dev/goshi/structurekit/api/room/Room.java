package dev.goshi.structurekit.api.room;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Palette;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;

public record Room(Blueprint blueprint, int weight, Set<String> tags, int min, int max, Palette palette) {
	public Room {
		tags = java.util.Collections.unmodifiableSortedSet(new TreeSet<>(tags));
	}

	public boolean hasTag(String tag) { return tags.contains(tag); }

	public static final class Draft {
		int weight = 1;
		final Set<String> tags = new LinkedHashSet<>();
		int min = 0;
		int max = Integer.MAX_VALUE;
		Palette palette;

		Draft() {
		}
	}

	static Room of(Blueprint bp, RoomOption... options) {
		Draft d = new Draft();
		if (bp != null) d.tags.addAll(bp.tags());
		for (RoomOption o : options) o.apply(d);
		return new Room(bp, d.weight, d.tags, d.min, d.max, d.palette);
	}
}
