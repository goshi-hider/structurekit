package dev.goshi.structurekit.api.blueprint;

import java.util.List;
import java.util.Map;

final class CanonicalGrid {
	final int sx, sy, sz;
	final int[] cells;
	final List<BlockDef> states;
	final Map<Integer, BlockEntityData> blockEntities;
	final List<EntitySpec> entities;

	CanonicalGrid(int sx, int sy, int sz, int[] cells, List<BlockDef> states,
				  Map<Integer, BlockEntityData> blockEntities, List<EntitySpec> entities) {
		this.sx = sx;
		this.sy = sy;
		this.sz = sz;
		this.cells = cells;
		this.states = states;
		this.blockEntities = blockEntities;
		this.entities = entities;
	}
}
