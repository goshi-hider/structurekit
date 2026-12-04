package dev.goshi.structurekit.api.blueprint;

import net.minecraft.resources.Identifier;

import dev.goshi.structurekit.internal.SkStats;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public final class Blueprint {
	public static final int MAX_SIZE = 256;
	public static final int MAX_VOLUME = 4_000_000;

	private static final int CACHE_SIZE = 32;

	private record CanonKey(long seed, Palette palette) {}
	private record BakeKey(long seed, Palette palette, Rot rot, Mirror mirror) {}

	private final Identifier id;
	private final int sx, sy, sz;
	private final Palette defaultPalette;
	private final List<Consumer<BuildContext>> steps;
	private final TerrainOptions terrain;
	private final List<Connector> connectors;
	private final Set<String> tags;
	private final Set<Identifier> allowedPalettes;

	private final Map<CanonKey, CanonicalGrid> canonCache = lru();
	private final Map<BakeKey, BakedBlueprint> bakeCache = lru();

	Blueprint(Identifier id, int sx, int sy, int sz, Palette defaultPalette, List<Consumer<BuildContext>> steps,
			  TerrainOptions terrain, List<Connector> connectors, Set<String> tags, Set<Identifier> allowedPalettes) {
		this.id = id;
		this.sx = sx;
		this.sy = sy;
		this.sz = sz;
		this.defaultPalette = defaultPalette;
		this.steps = steps;
		this.terrain = terrain;
		this.connectors = connectors;
		this.tags = tags;
		this.allowedPalettes = allowedPalettes;
	}

	private static <K, V> Map<K, V> lru() {
		return new LinkedHashMap<>(16, 0.75f, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<K, V> eldest) { return size() > CACHE_SIZE; }
		};
	}

	public static BlueprintBuilder builder(Identifier id, int sizeX, int sizeY, int sizeZ) {
		return new BlueprintBuilder(id, sizeX, sizeY, sizeZ);
	}

	public Identifier id() { return id; }
	public int sizeX() { return sx; }
	public int sizeY() { return sy; }
	public int sizeZ() { return sz; }
	public Palette defaultPalette() { return defaultPalette; }
	public TerrainOptions terrain() { return terrain; }
	public List<Connector> connectors() { return connectors; }

	public Set<String> tags() { return tags; }

	public Set<Identifier> allowedPalettes() { return allowedPalettes; }

	public boolean allowsPalette(Palette palette) {
		return allowedPalettes.isEmpty() || allowedPalettes.contains(palette.id());
	}

	public int[] transformCell(int x, int y, int z, Rot rot, Mirror mirror) {
		return transformCell(sx, sz, x, y, z, rot, mirror);
	}

	public static int[] transformCell(int sizeX, int sizeZ, int x, int y, int z, Rot rot, Mirror mirror) {
		Transform t = new Transform(rot, mirror, sizeX, sizeZ);
		return new int[]{t.mapX(x, z), y, t.mapZ(x, z)};
	}

	public List<Connector> connectors(Rot rot, Mirror mirror) {
		return BakedBlueprint.transformConnectors(connectors, new Transform(rot, mirror, sx, sz), rot, mirror);
	}

	public BakedBlueprint bake(long seed) {
		return bake(seed, defaultPalette, Rot.NONE, Mirror.NONE);
	}

	public BakedBlueprint bake(long seed, Palette palette, Rot rot, Mirror mirror) {
		Palette pal = palette == null ? defaultPalette : palette;
		BakeKey key = new BakeKey(seed, pal, rot, mirror);
		synchronized (bakeCache) {
			BakedBlueprint hit = bakeCache.get(key);
			SkStats.bake(hit != null);
			if (hit != null) return hit;
		}
		BakedBlueprint made = BakedBlueprint.create(this, canonical(seed, pal), rot, mirror, pal, seed);
		synchronized (bakeCache) {
			BakedBlueprint raced = bakeCache.putIfAbsent(key, made);
			return raced != null ? raced : made;
		}
	}

	private CanonicalGrid canonical(long seed, Palette pal) {
		CanonKey key = new CanonKey(seed, pal);
		synchronized (canonCache) {
			CanonicalGrid hit = canonCache.get(key);
			if (hit != null) return hit;
		}
		long t0 = System.nanoTime();
		BuildContext ctx = new BuildContext(id, sx, sy, sz, pal, seed);
		try {
			for (Consumer<BuildContext> step : steps) step.accept(ctx);
		} catch (BlueprintException e) {
			throw e;
		} catch (RuntimeException e) {
			throw new BlueprintException("Blueprint " + id + ": build step failed: " + e, e);
		}
		CanonicalGrid made = ctx.finish();
		SkStats.build(System.nanoTime() - t0);
		synchronized (canonCache) {
			CanonicalGrid raced = canonCache.putIfAbsent(key, made);
			return raced != null ? raced : made;
		}
	}
}
