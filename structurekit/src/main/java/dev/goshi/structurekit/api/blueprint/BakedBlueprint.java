package dev.goshi.structurekit.api.blueprint;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class BakedBlueprint {
	private final Blueprint blueprint;
	private final Rot rot;
	private final Mirror mirror;
	private final Palette palette;
	private final long seed;
	private final int sx, sy, sz;
	private final int[] cells;
	private final BlockDef[] states;
	private final Map<Integer, BlockEntityData> blockEntities;
	private final List<EntitySpec> entities;
	private final List<Connector> connectors;

	private BakedBlueprint(Blueprint bp, Rot rot, Mirror mirror, Palette palette, long seed, int sx, int sy, int sz,
						   int[] cells, BlockDef[] states, Map<Integer, BlockEntityData> be, List<EntitySpec> entities,
						   List<Connector> connectors) {
		this.blueprint = bp;
		this.rot = rot;
		this.mirror = mirror;
		this.palette = palette;
		this.seed = seed;
		this.sx = sx;
		this.sy = sy;
		this.sz = sz;
		this.cells = cells;
		this.states = states;
		this.blockEntities = be;
		this.entities = entities;
		this.connectors = connectors;
	}

	static BakedBlueprint create(Blueprint bp, CanonicalGrid g, Rot rot, Mirror mirror, Palette palette, long seed) {
		Transform t = new Transform(rot, mirror, g.sx, g.sz);
		int nx = t.outSizeX(), nz = t.outSizeZ(), ny = g.sy;

		BlockDef[] states = new BlockDef[g.states.size()];
		for (int i = 0; i < states.length; i++) states[i] = PropertyTransform.apply(g.states.get(i), rot, mirror);

		int[] cells = new int[nx * ny * nz];
		Map<Integer, Integer> remap = new HashMap<>();
		for (int y = 0; y < g.sy; y++) {
			for (int z = 0; z < g.sz; z++) {
				for (int x = 0; x < g.sx; x++) {
					int oldIdx = (y * g.sz + z) * g.sx + x;
					int newIdx = (y * nz + t.mapZ(x, z)) * nx + t.mapX(x, z);
					cells[newIdx] = g.cells[oldIdx];
					if (g.blockEntities.containsKey(oldIdx)) remap.put(oldIdx, newIdx);
				}
			}
		}
		Map<Integer, BlockEntityData> be = new HashMap<>();
		for (Map.Entry<Integer, Integer> e : remap.entrySet()) be.put(e.getValue(), g.blockEntities.get(e.getKey()));

		List<EntitySpec> ents = new ArrayList<>();
		for (EntitySpec e : g.entities) {
			EntitySpec.NbtData n = e.nbt() == null ? null
					: new EntitySpec.NbtData(e.nbt().snbt(), t.mapX(e.nbt().blockX(), e.nbt().blockZ()), e.nbt().blockY(), t.mapZ(e.nbt().blockX(), e.nbt().blockZ()));
			ents.add(e.at(t.mapXc(e.x(), e.z()), e.y(), t.mapZc(e.x(), e.z()), t.mapYaw(e.yaw()), n));
		}

		return new BakedBlueprint(bp, rot, mirror, palette, seed, nx, ny, nz, cells, states, Map.copyOf(be), List.copyOf(ents),
				transformConnectors(bp.connectors(), t, rot, mirror));
	}

	static List<Connector> transformConnectors(List<Connector> connectors, Transform t, Rot rot, Mirror mirror) {
		List<Connector> conns = new ArrayList<>();
		for (Connector c : connectors) {
			boolean alongX = c.facing().axis() == Facing.Axis.Z;
			int bx = c.x() + (alongX ? c.width() - 1 : 0), bz = c.z() + (alongX ? 0 : c.width() - 1);
			int ax2 = t.mapX(c.x(), c.z()), az2 = t.mapZ(c.x(), c.z());
			int bx2 = t.mapX(bx, bz), bz2 = t.mapZ(bx, bz);
			conns.add(new Connector(c.name(), c.type(), Math.min(ax2, bx2), c.y(), Math.min(az2, bz2),
					c.facing().mirror(mirror).rotate(rot), c.width(), c.height()));
		}
		return List.copyOf(conns);
	}

	public Blueprint blueprint() { return blueprint; }
	public Identifier id() { return blueprint.id(); }
	public Rot rotation() { return rot; }
	public Mirror mirror() { return mirror; }
	public Palette palette() { return palette; }
	public long seed() { return seed; }
	public TerrainOptions terrain() { return blueprint.terrain(); }
	public int sizeX() { return sx; }
	public int sizeY() { return sy; }
	public int sizeZ() { return sz; }
	public List<EntitySpec> entities() { return entities; }
	public List<Connector> connectors() { return connectors; }

	public BlockDef blockAt(int x, int y, int z) {
		int s = cells[(y * sz + z) * sx + x];
		return s < 0 ? null : states[s];
	}

	public BlockEntityData blockEntityAt(int x, int y, int z) {
		return blockEntities.get((y * sz + z) * sx + x);
	}

	public int writtenCells() {
		int n = 0;
		for (int c : cells) if (c >= 0) n++;
		return n;
	}
}
