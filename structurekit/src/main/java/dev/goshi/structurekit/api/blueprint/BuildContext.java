package dev.goshi.structurekit.api.blueprint;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BuildContext {
	private final Identifier id;
	private final int sx, sy, sz;
	private final Palette palette;
	private final long seed;
	private final SkRandom random;
	private final int[] cells;
	private final List<BlockDef> states = new ArrayList<>();
	private final Map<BlockDef, Integer> stateIndex = new HashMap<>();
	private final Map<Integer, BlockEntityData> blockEntities = new LinkedHashMap<>();
	private final List<EntitySpec> entities = new ArrayList<>();
	private int ox, oy, oz;

	BuildContext(Identifier id, int sx, int sy, int sz, Palette palette, long seed) {
		this.id = id;
		this.sx = sx;
		this.sy = sy;
		this.sz = sz;
		this.palette = palette;
		this.seed = seed;
		this.random = new SkRandom(SkRandom.mix(seed ^ id.toString().hashCode()));
		this.cells = new int[sx * sy * sz];
		Arrays.fill(cells, -1);
	}

	public Identifier blueprintId() { return id; }
	public int sizeX() { return sx; }
	public int sizeY() { return sy; }
	public int sizeZ() { return sz; }
	public Palette palette() { return palette; }
	public long seed() { return seed; }

	public SkRandom random() { return random; }

	public long hash(int x, int y, int z, int salt) { return SkRandom.hash(seed, x, y, z, salt); }

	public boolean inBounds(int x, int y, int z) {
		x += ox; y += oy; z += oz;
		return x >= 0 && y >= 0 && z >= 0 && x < sx && y < sy && z < sz;
	}

	public void withOffset(int dx, int dy, int dz, Runnable body) {
		ox += dx; oy += dy; oz += dz;
		try {
			body.run();
		} finally {
			ox -= dx; oy -= dy; oz -= dz;
		}
	}

	public BlockDef resolve(BlockSource source, int x, int y, int z) {
		return source.resolve(this, x + ox, y + oy, z + oz);
	}

	public void set(int x, int y, int z, BlockSource source) {
		BlockDef d = resolve(source, x, y, z);
		write(x + ox, y + oy, z + oz, d);
	}

	public void setWith(int x, int y, int z, BlockSource source, String... props) {
		BlockDef d = resolve(source, x, y, z);
		for (int i = 0; i + 1 < props.length; i += 2) d = d.with(props[i], props[i + 1]);
		write(x + ox, y + oy, z + oz, d);
	}

	public void air(int x, int y, int z) { set(x, y, z, BlockDef.AIR); }

	public BlockDef get(int x, int y, int z) {
		x += ox; y += oy; z += oz;
		if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz) return null;
		int s = cells[index(x, y, z)];
		return s < 0 ? null : states.get(s);
	}

	public void blockEntity(int x, int y, int z, BlockEntityData data) {
		int ax = x + ox, ay = y + oy, az = z + oz;
		check(ax, ay, az);
		if (cells[index(ax, ay, az)] < 0) {
			throw new BlueprintException("Blueprint " + id + ": block entity at (" + ax + "," + ay + "," + az + ") has no block; set the block first");
		}
		blockEntities.put(index(ax, ay, az), data);
	}

	public void entity(EntitySpec spec) {
		EntitySpec s = spec.at(spec.x() + ox, spec.y() + oy, spec.z() + oz, spec.yaw(), spec.nbt() == null ? null : spec.nbt().offset(ox, oy, oz));
		if (s.x() < 0 || s.y() < 0 || s.z() < 0 || s.x() >= sx || s.y() >= sy || s.z() >= sz) {
			throw new BlueprintException("Blueprint " + id + ": entity " + spec.typeId() + " at (" + s.x() + "," + s.y() + "," + s.z() + ") is outside the blueprint");
		}
		entities.add(s);
	}

	private int index(int x, int y, int z) { return (y * sz + z) * sx + x; }

	private void check(int x, int y, int z) {
		if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz) {
			throw new BlueprintException("Blueprint " + id + ": position (" + x + "," + y + "," + z
					+ ") is outside its bounds (size " + sx + "x" + sy + "x" + sz + ")");
		}
	}

	private void write(int x, int y, int z, BlockDef d) {
		check(x, y, z);
		Integer s = stateIndex.get(d);
		if (s == null) {
			s = states.size();
			states.add(d);
			stateIndex.put(d, s);
		}
		int i = index(x, y, z);
		if (cells[i] != s) blockEntities.remove(i);
		cells[i] = s;
	}

	CanonicalGrid finish() {
		AutoConnect.apply(sx, sy, sz, cells, states);
		return new CanonicalGrid(sx, sy, sz, cells, List.copyOf(states), Map.copyOf(blockEntities), List.copyOf(entities));
	}
}
