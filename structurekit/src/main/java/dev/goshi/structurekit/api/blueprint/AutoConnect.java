package dev.goshi.structurekit.api.blueprint;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

final class AutoConnect {
	private enum Kind { FENCE, NETHER_FENCE, WALL, PANE }

	private static final String[] NON_FULL = {
			"stairs", "slab", "door", "torch", "lantern", "sign", "banner", "ladder", "button", "plate", "carpet", "_bed",
			"chest", "fence", "wall", "pane", "bars", "leaves", "head", "skull", "candle", "_pot", "bell", "anvil", "lever",
			"rail", "vine", "sapling", "cobweb", "air", "water", "lava", "fire", "rod", "chain", "tripwire"};

	private AutoConnect() {
	}

	private static Kind kindOf(BlockDef d) {
		String p = d.path();
		if (p.equals("nether_brick_fence")) return Kind.NETHER_FENCE;
		if (p.endsWith("_fence")) return Kind.FENCE;
		if (p.endsWith("_wall")) return Kind.WALL;
		if (p.equals("iron_bars") || p.endsWith("_pane")) return Kind.PANE;
		return null;
	}

	private static boolean isFull(BlockDef d) {
		if (d.isAir()) return false;
		String p = d.path();
		for (String t : NON_FULL) {
			if (p.contains(t)) return false;
		}
		return true;
	}

	private static boolean isGate(BlockDef d) { return d.path().endsWith("_fence_gate"); }

	static void apply(int sx, int sy, int sz, int[] cells, List<BlockDef> states) {
		int n = states.size();
		Kind[] kinds = new Kind[n];
		boolean any = false;
		for (int i = 0; i < n; i++) {
			BlockDef d = states.get(i);
			Kind k = kindOf(d);
			if (k != null && !d.has("north") && !d.has("east") && !d.has("south") && !d.has("west")) {
				kinds[i] = k;
				any = true;
			}
		}
		if (!any) return;

		int[] orig = cells.clone();
		List<BlockDef> origStates = new ArrayList<>(states);
		Map<BlockDef, Integer> index = new HashMap<>();
		for (int i = 0; i < states.size(); i++) index.putIfAbsent(states.get(i), i);

		for (int y = 0; y < sy; y++) {
			for (int z = 0; z < sz; z++) {
				for (int x = 0; x < sx; x++) {
					int i = (y * sz + z) * sx + x;
					int s = orig[i];
					if (s < 0 || kinds[s] == null) continue;
					Kind kind = kinds[s];
					boolean[] c = new boolean[4];
					for (int h = 0; h < 4; h++) {
						Facing dir = Facing.HORIZONTALS[h];
						int nx = x + dir.dx(), nz = z + dir.dz();
						if (nx < 0 || nz < 0 || nx >= sx || nz >= sz) continue;
						int ns = orig[(y * sz + nz) * sx + nx];
						if (ns < 0) continue;
						c[h] = connects(kind, origStates.get(ns), dir);
					}
					BlockDef d = origStates.get(s);
					TreeMap<String, String> props = new TreeMap<>(d.properties());
					for (int h = 0; h < 4; h++) {
						String key = Facing.HORIZONTALS[h].getName();
						if (kind == Kind.WALL) props.put(key, c[h] ? "low" : "none");
						else props.put(key, Boolean.toString(c[h]));
					}
					if (kind == Kind.WALL) {
						boolean straight = (c[0] && c[2] && !c[1] && !c[3]) || (c[1] && c[3] && !c[0] && !c[2]);
						props.put("up", Boolean.toString(!straight));
					}
					BlockDef nd = BlockDef.of(d.id());
					for (Map.Entry<String, String> e : props.entrySet()) nd = nd.with(e.getKey(), e.getValue());
					Integer idx = index.get(nd);
					if (idx == null) {
						idx = states.size();
						states.add(nd);
						index.put(nd, idx);
					}
					cells[i] = idx;
				}
			}
		}
	}

	private static boolean connects(Kind self, BlockDef n, Facing dir) {
		Kind nk = kindOf(n);
		if (nk == self) return true;
		if (self == Kind.FENCE || self == Kind.NETHER_FENCE || self == Kind.WALL) {
			if (isGate(n)) {
				Facing gf = Facing.parse(n.get("facing") == null ? "north" : n.get("facing"));
				if (gf != null && gf.axis() != dir.axis()) return true;
			}
		}
		if (self == Kind.WALL && nk == Kind.PANE) return true;
		if (self == Kind.PANE && nk == Kind.WALL) return true;
		return isFull(n);
	}
}
