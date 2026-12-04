package dev.goshi.structurekit.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.LongAdder;

public final class SkStats {
	private static final LongAdder BUILDS = new LongAdder(), BUILD_NS = new LongAdder();
	private static final LongAdder BAKE_HITS = new LongAdder(), BAKE_MISSES = new LongAdder();
	private static final LongAdder WRITES = new LongAdder(), WRITE_NS = new LongAdder();
	private static final LongAdder LAYOUTS = new LongAdder(), LAYOUT_NS = new LongAdder();
	private static final LongAdder STARTS = new LongAdder(), HOOK_NS = new LongAdder(), CANCELLED = new LongAdder();
	private static final LongAdder ATTACHED = new LongAdder(), EVENT_PIECES = new LongAdder();
	private static volatile long since = System.currentTimeMillis();

	private SkStats() {
	}

	public static void build(long nanos) { BUILDS.increment(); BUILD_NS.add(nanos); }

	public static void bake(boolean hit) { (hit ? BAKE_HITS : BAKE_MISSES).increment(); }

	public static void write(long nanos) { WRITES.increment(); WRITE_NS.add(nanos); }

	public static void layout(long nanos) { LAYOUTS.increment(); LAYOUT_NS.add(nanos); }

	public static void start(long nanos, boolean cancelled, int attached, int eventPieces) {
		STARTS.increment();
		HOOK_NS.add(nanos);
		if (cancelled) CANCELLED.increment();
		ATTACHED.add(attached);
		EVENT_PIECES.add(eventPieces);
	}

	public static void reset() {
		for (LongAdder a : new LongAdder[]{BUILDS, BUILD_NS, BAKE_HITS, BAKE_MISSES, WRITES, WRITE_NS, LAYOUTS, LAYOUT_NS, STARTS, HOOK_NS, CANCELLED, ATTACHED, EVENT_PIECES}) a.reset();
		since = System.currentTimeMillis();
	}

	public static List<String> describe() {
		List<String> out = new ArrayList<>();
		out.add("StructureKit stats for the last " + (System.currentTimeMillis() - since) / 1000 + " s (all threads):");
		long hits = BAKE_HITS.sum(), misses = BAKE_MISSES.sum();
		out.add("  blueprint builds: " + BUILDS.sum() + avg(BUILD_NS, BUILDS) + "; bake cache " + hits + " hit(s) / " + misses + " miss(es)"
				+ (hits + misses > 0 ? " (" + (100 * hits / (hits + misses)) + "% hits)" : ""));
		out.add("  piece writes (piece x chunk): " + WRITES.sum() + avg(WRITE_NS, WRITES) + ", total " + WRITE_NS.sum() / 1_000_000 + " ms");
		out.add("  room layouts: " + LAYOUTS.sum() + avg(LAYOUT_NS, LAYOUTS));
		out.add("  structure starts seen: " + STARTS.sum() + avg(HOOK_NS, STARTS) + " in the hook; cancelled " + CANCELLED.sum()
				+ ", attachment pieces " + ATTACHED.sum() + ", event pieces " + EVENT_PIECES.sum());
		return out;
	}

	private static String avg(LongAdder nanos, LongAdder count) {
		long n = count.sum();
		return n == 0 ? "" : String.format(" (avg %.3f ms)", nanos.sum() / 1e6 / n);
	}
}
