package dev.goshi.structurekit.api.room;

import dev.goshi.structurekit.api.blueprint.Palette;

import java.util.Arrays;

public final class RoomRules {
	private RoomRules() {
	}

	public static RoomOption weight(int weight) { return d -> d.weight = weight; }

	public static RoomOption tags(String... tags) { return d -> d.tags.addAll(Arrays.asList(tags)); }

	public static RoomOption min(int n) { return d -> d.min = n; }

	public static RoomOption max(int n) { return d -> d.max = n; }

	public static RoomOption palette(Palette palette) { return d -> d.palette = palette; }

	public static String tag(String tag) { return tag; }

	public static Count exactly(int n) { return Count.exactly(n); }

	public static Count atLeast(int n) { return Count.atLeast(n); }

	public static Count atMost(int n) { return Count.atMost(n); }

	public static Count between(int min, int max) { return Count.between(min, max); }
}
