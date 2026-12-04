package dev.goshi.structurekit.internal.room;

import dev.goshi.structurekit.api.event.RoomSelected;
import dev.goshi.structurekit.api.event.RoomSelection;
import dev.goshi.structurekit.api.event.StructureKitEvents;
import dev.goshi.structurekit.internal.SkStats;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Connector;
import dev.goshi.structurekit.api.blueprint.ConnectorMatcher;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.blueprint.SkRandom;
import dev.goshi.structurekit.api.room.Room;
import dev.goshi.structurekit.api.room.RoomLayout;
import dev.goshi.structurekit.api.room.Theme;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RoomGenerator {
	private static final int GROWTH_GUARD = 20_000;
	static final long WORK_BUDGET = 3_000_000L;
	private static final int REPAIR_ENDS_PER_STEP = 48;
	private static final int CELL = 16;

	private RoomGenerator() {
	}

	public static RoomLayout generate(Theme theme, long seed, int budget) {
		return generate(theme, seed, budget, StructureKitEvents.ROOM_SELECTED.invoker());
	}

	public static RoomLayout generate(Theme theme, long seed, int budget, RoomSelected filter) {
		long t0 = System.nanoTime();
		try {
			return generate0(theme, seed, budget, filter);
		} finally {
			SkStats.layout(System.nanoTime() - t0);
		}
	}

	private static RoomLayout generate0(Theme theme, long seed, int budget, RoomSelected filter) {
		int attempts = Math.max(1, theme.retryBudget() != null ? theme.retryBudget() : budget);
		Shared shared = new Shared();
		Attempt best = null;
		int used = 0;
		for (int i = 0; i < attempts; i++) {
			Attempt a = new Attempt(theme, new SkRandom(SkRandom.mix(seed + 0x9E3779B97F4A7C15L * (i + 1))), shared, filter, seed);
			a.run();
			used = i + 1;
			if (a.problems.isEmpty()) return a.toLayout(seed, used, false);
			if (best == null || a.better(best)) best = a;
			if (shared.work > WORK_BUDGET) break;
		}
		return best.toLayout(seed, used, true);
	}

	private static final class Shared {
		final Map<Blueprint, List<Connector>[]> connectors = new IdentityHashMap<>();
		long work;

		@SuppressWarnings("unchecked")
		List<Connector> connectors(Blueprint bp, Rot rot) {
			List<Connector>[] byRot = connectors.computeIfAbsent(bp, b -> new List[4]);
			List<Connector> l = byRot[rot.ordinal()];
			if (l == null) byRot[rot.ordinal()] = l = bp.connectors(rot, Mirror.NONE);
			return l;
		}
	}

	private static final class Node {
		final Room room;
		final Blueprint bp;
		final Palette palette;
		final Rot rot;
		final int x, y, z;
		final Box box;
		final int depth, parent;
		final boolean cap;
		final List<Connector> conns;
		final boolean[] used;
		int children;
		boolean removed;
		int parentConn = -1;
		int ownConn = -1;

		Node(Room room, Blueprint bp, Palette palette, Rot rot, int x, int y, int z, int depth, int parent, boolean cap, List<Connector> local) {
			this.room = room;
			this.bp = bp;
			this.palette = palette;
			this.rot = rot;
			this.x = x;
			this.y = y;
			this.z = z;
			int sx = rot.swapsAxes() ? bp.sizeZ() : bp.sizeX(), sz = rot.swapsAxes() ? bp.sizeX() : bp.sizeZ();
			this.box = new Box(x, y, z, x + sx - 1, y + bp.sizeY() - 1, z + sz - 1);
			this.depth = depth;
			this.parent = parent;
			this.cap = cap;
			List<Connector> world = new ArrayList<>(local.size());
			for (Connector c : local) world.add(new Connector(c.name(), c.type(), c.x() + x, c.y() + y, c.z() + z, c.facing(), c.width(), c.height()));
			this.conns = world;
			this.used = new boolean[world.size()];
		}
	}

	private record End(int node, int conn) {}

	private record Join(int a, int connA, int b, int connB, boolean loop) {}

	private static final class Attempt {
		final Theme theme;
		final SkRandom rnd;
		final Shared shared;
		final Map<Long, List<Integer>> grid = new HashMap<>();
		final List<Node> nodes = new ArrayList<>();
		final List<End> open = new ArrayList<>();
		final List<End> dead = new ArrayList<>();
		final List<Join> joins = new ArrayList<>();
		final Map<Room, Integer> roomCounts = new IdentityHashMap<>();
		final List<String> problems = new ArrayList<>();
		final List<String> openEnds = new ArrayList<>();
		int rooms;
		int startCx, startCz;

		final RoomSelected filter;
		final long layoutSeed;

		Attempt(Theme theme, SkRandom rnd, Shared shared, RoomSelected filter, long layoutSeed) {
			this.theme = theme;
			this.rnd = rnd;
			this.shared = shared;
			this.filter = filter;
			this.layoutSeed = layoutSeed;
		}

		boolean allowed(Room room, Blueprint bp, boolean cap, boolean start, Rot rot, Box box, int depth, Blueprint parent) {
			if (filter == null) return true;
			return filter.allow(new RoomSelection(theme.id(), layoutSeed, bp.id(), room == null ? Set.of() : room.tags(), start, cap, rot, box, depth,
					parent == null ? null : parent.id(), rooms));
		}

		void run() {
			int target = rnd.nextInt(theme.minRooms(), theme.maxRooms());
			List<Room> starts = weightedOrder(theme.starts());
			Rot rot = Rot.fromQuarterTurns(rnd.nextInt(4));
			Room start = null;
			for (Room r : starts) {
				int sx = rot.swapsAxes() ? r.blueprint().sizeZ() : r.blueprint().sizeX(), sz = rot.swapsAxes() ? r.blueprint().sizeX() : r.blueprint().sizeZ();
				if (allowed(r, r.blueprint(), false, true, rot, new Box(0, 0, 0, sx - 1, r.blueprint().sizeY() - 1, sz - 1), 0, null)) {
					start = r;
					break;
				}
			}
			if (start == null) {
				problems.add("every start room was vetoed by a ROOM_SELECTED listener; using " + starts.get(0).blueprint().id());
				start = starts.get(0);
			}
			Node s = new Node(start, start.blueprint(), palette(start), rot, 0, 0, 0, 0, -1, false, shared.connectors(start.blueprint(), rot));
			startCx = (s.box.minX() + s.box.maxX()) / 2;
			startCz = (s.box.minZ() + s.box.maxZ()) / 2;
			add(s);

			int guard = 0;
			while (!open.isEmpty() && rooms < target && guard++ < GROWTH_GUARD && shared.work <= WORK_BUDGET) {
				End e = open.remove(rnd.nextInt(open.size()));
				if (theme.loops() && tryLoop(e)) continue;
				if (!canGrowFrom(e)) {
					dead.add(e);
					continue;
				}
				List<Room> candidates = eligible(target, false);
				if (!tryAttachAny(e, candidates)) dead.add(e);
			}
			dead.addAll(open);
			open.clear();

			repair();
			problems.addAll(unmet());
			if (theme.loops()) closeLoops();
			cap();
		}

		boolean canGrowFrom(End e) {
			Node n = nodes.get(e.node());
			return !n.removed && !n.cap && n.depth < theme.maxDepth() && n.children < theme.maxBranching();
		}

		List<Room> eligible(int target, boolean repairOnly) {
			int slots = target - rooms;
			int ruleUnmet = unmetRuleMinimum();
			boolean focus = ruleUnmet > 0 && (repairOnly || ruleUnmet >= slots);
			List<Room> out = new ArrayList<>();
			for (Room r : theme.rooms()) {
				if (count(r) >= r.max()) continue;
				if (exceedsTagMax(r)) continue;
				if (focus && !helps(r)) continue;
				out.add(r);
			}
			return out;
		}

		boolean tryAttachAny(End e, List<Room> candidates) {
			for (Room r : weightedOrder(candidates)) {
				if (tryAttach(e, r.blueprint(), r, false)) return true;
			}
			return false;
		}

		boolean tryAttach(End e, Blueprint bp, Room room, boolean cap) {
			Node from = nodes.get(e.node());
			Connector a = from.conns.get(e.conn());
			int[] rots = shuffled(4);
			for (int ri : rots) {
				Rot rot = Rot.fromQuarterTurns(ri);
				List<Connector> local = shared.connectors(bp, rot);
				int sx = rot.swapsAxes() ? bp.sizeZ() : bp.sizeX(), sz = rot.swapsAxes() ? bp.sizeX() : bp.sizeZ();
				int[] order = shuffled(local.size());
				for (int ci : order) {
					Connector b = local.get(ci);
					if (!ConnectorMatcher.compatible(a, b)) continue;
					int[] o = ConnectorMatcher.alignOrigin(0, 0, 0, a, b);
					Box candidate = new Box(o[0], o[1], o[2], o[0] + sx - 1, o[1] + bp.sizeY() - 1, o[2] + sz - 1);
					if (!fits(candidate)) continue;
					if (!allowed(room, bp, cap, false, rot, candidate, from.depth + 1, from.bp)) continue;
					Node n = new Node(room, bp, cap ? palette(null) : palette(room), rot, o[0], o[1], o[2], from.depth + 1, e.node(), cap, local);
					n.parentConn = e.conn();
					n.ownConn = ci;
					from.used[e.conn()] = true;
					from.children++;
					int idx = add(n);
					n.used[ci] = true;
					open.removeIf(x -> x.node() == idx && x.conn() == n.ownConn);
					joins.add(new Join(e.node(), e.conn(), idx, ci, false));
					return true;
				}
			}
			return false;
		}

		int add(Node n) {
			int idx = nodes.size();
			nodes.add(n);
			for (int cx = Math.floorDiv(n.box.minX(), CELL); cx <= Math.floorDiv(n.box.maxX(), CELL); cx++) {
				for (int cz = Math.floorDiv(n.box.minZ(), CELL); cz <= Math.floorDiv(n.box.maxZ(), CELL); cz++) {
					grid.computeIfAbsent(cell(cx, cz), k -> new ArrayList<>(4)).add(idx);
				}
			}
			if (!n.cap) {
				rooms++;
				roomCounts.merge(n.room, 1, Integer::sum);
				for (int i = 0; i < n.conns.size(); i++) open.add(new End(idx, i));
			}
			return idx;
		}

		boolean fits(Box b) {
			if (b.minY() < theme.minDy() || b.minY() > theme.maxDy()) return false;
			int r = theme.maxRadius();
			if (Math.abs(b.minX() - startCx) > r || Math.abs(b.maxX() - startCx) > r) return false;
			if (Math.abs(b.minZ() - startCz) > r || Math.abs(b.maxZ() - startCz) > r) return false;
			shared.work++;
			for (int cx = Math.floorDiv(b.minX(), CELL); cx <= Math.floorDiv(b.maxX(), CELL); cx++) {
				for (int cz = Math.floorDiv(b.minZ(), CELL); cz <= Math.floorDiv(b.maxZ(), CELL); cz++) {
					List<Integer> in = grid.get(cell(cx, cz));
					if (in == null) continue;
					for (int i : in) {
						Node n = nodes.get(i);
						if (!n.removed && n.box.intersection(b) != null) return false;
					}
				}
			}
			return true;
		}

		static long cell(int cx, int cz) {
			return ((long) cx << 32) ^ (cz & 0xffffffffL);
		}

		boolean tryLoop(End e) {
			Node n = nodes.get(e.node());
			Connector a = n.conns.get(e.conn());
			for (List<End> list : List.of(open, dead)) {
				for (int i = 0; i < list.size(); i++) {
					End o = list.get(i);
					if (o.node() == e.node()) continue;
					Node m = nodes.get(o.node());
					if (m.removed || m.used[o.conn()]) continue;
					Connector b = m.conns.get(o.conn());
					if (!ConnectorMatcher.compatible(a, b)) continue;
					if (b.x() != a.x() + a.facing().dx() || b.y() != a.y() + a.facing().dy() || b.z() != a.z() + a.facing().dz()) continue;
					list.remove(i);
					n.used[e.conn()] = true;
					m.used[o.conn()] = true;
					joins.add(new Join(e.node(), e.conn(), o.node(), o.conn(), true));
					return true;
				}
			}
			return false;
		}

		void closeLoops() {
			for (End e : new ArrayList<>(dead)) {
				Node n = nodes.get(e.node());
				if (n.removed || n.used[e.conn()] || !dead.remove(e)) continue;
				if (!tryLoop(e)) dead.add(e);
			}
		}

		void repair() {
			int guard = theme.maxRooms() + 16;
			while (guard-- > 0 && unmetMinimum() > 0 && shared.work <= WORK_BUDGET) {
				boolean placed = false;
				if (rooms < theme.maxRooms()) {
					List<Room> helpers = eligible(theme.maxRooms(), true);
					if (!helpers.isEmpty()) {
						List<End> ends = new ArrayList<>(dead);
						shuffle(ends);
						if (ends.size() > REPAIR_ENDS_PER_STEP) ends = ends.subList(0, REPAIR_ENDS_PER_STEP);
						for (End e : ends) {
							Node n = nodes.get(e.node());
							if (n.removed || n.used[e.conn()] || !canGrowFrom(e)) continue;
							if (tryAttachAny(e, helpers)) {
								dead.remove(e);
								placed = true;
								break;
							}
						}
					}
				}
				if (placed) {
					collectOpen();
					continue;
				}
				if (!removeLeaf()) break;
			}
			collectOpen();
		}

		void collectOpen() {
			dead.addAll(open);
			open.clear();
		}

		boolean removeLeaf() {
			List<Integer> leaves = new ArrayList<>();
			for (int i = 1; i < nodes.size(); i++) {
				Node n = nodes.get(i);
				if (n.removed || n.cap || n.children > 0 || hasLoop(i)) continue;
				if (count(n.room) - 1 < n.room.min()) continue;
				if (neededByTagMin(n.room)) continue;
				leaves.add(i);
			}
			if (leaves.isEmpty()) return false;
			int idx = leaves.get(rnd.nextInt(leaves.size()));
			Node n = nodes.get(idx);
			n.removed = true;
			rooms--;
			roomCounts.merge(n.room, -1, Integer::sum);
			Node p = nodes.get(n.parent);
			p.children--;
			p.used[n.parentConn] = false;
			joins.removeIf(j -> j.b() == idx || j.a() == idx);
			dead.removeIf(e -> e.node() == idx);
			open.removeIf(e -> e.node() == idx);
			dead.add(new End(n.parent, n.parentConn));
			return true;
		}

		boolean hasLoop(int idx) {
			for (Join j : joins) if (j.loop() && (j.a() == idx || j.b() == idx)) return true;
			return false;
		}

		void cap() {
			List<End> ends = new ArrayList<>(dead);
			dead.clear();
			for (End e : ends) {
				Node n = nodes.get(e.node());
				if (n.removed || n.used[e.conn()]) continue;
				boolean capped = false;
				for (Blueprint c : theme.caps()) {
					if (tryAttach(e, c, null, true)) {
						capped = true;
						break;
					}
				}
				if (!capped) {
					Connector c = n.conns.get(e.conn());
					openEnds.add("#" + e.node() + "." + c.name() + " at " + c.x() + "," + c.y() + "," + c.z() + " facing " + c.facing().getName()
							+ (theme.caps().isEmpty() ? " (theme has no caps)" : " (no cap fits)"));
				}
			}
		}

		int count(Room r) {
			return roomCounts.getOrDefault(r, 0);
		}

		int countTag(String tag) {
			int n = 0;
			for (Map.Entry<Room, Integer> e : roomCounts.entrySet()) if (e.getKey().hasTag(tag)) n += e.getValue();
			return n;
		}

		boolean exceedsTagMax(Room r) {
			for (Theme.TagRule rule : theme.rules()) {
				if (r.hasTag(rule.tag()) && countTag(rule.tag()) + 1 > rule.count().max()) return true;
			}
			return false;
		}

		boolean helps(Room r) {
			if (count(r) < r.min()) return true;
			for (Theme.TagRule rule : theme.rules()) {
				if (r.hasTag(rule.tag()) && countTag(rule.tag()) < rule.count().min()) return true;
			}
			return false;
		}

		boolean neededByTagMin(Room r) {
			for (Theme.TagRule rule : theme.rules()) {
				if (r.hasTag(rule.tag()) && countTag(rule.tag()) - 1 < rule.count().min()) return true;
			}
			return false;
		}

		int unmetRuleMinimum() {
			int n = 0;
			for (Theme.TagRule rule : theme.rules()) n += Math.max(0, rule.count().min() - countTag(rule.tag()));
			for (Room r : theme.rooms()) n += Math.max(0, r.min() - count(r));
			return n;
		}

		int unmetMinimum() {
			return Math.max(unmetRuleMinimum(), theme.minRooms() - rooms);
		}

		List<String> unmet() {
			List<String> out = new ArrayList<>();
			if (rooms < theme.minRooms()) out.add("only " + rooms + " room(s), minRooms is " + theme.minRooms());
			for (Theme.TagRule rule : theme.rules()) {
				int c = countTag(rule.tag());
				if (!rule.count().contains(c)) out.add("tag \"" + rule.tag() + "\": " + c + " room(s), needs " + rule.count());
			}
			for (Room r : theme.rooms()) {
				if (count(r) < r.min()) out.add("room " + r.blueprint().id() + ": " + count(r) + ", needs at least " + r.min());
			}
			return out;
		}

		boolean better(Attempt o) {
			if (problems.size() != o.problems.size()) return problems.size() < o.problems.size();
			return rooms > o.rooms;
		}

		Palette palette(Room r) {
			if (r != null && r.palette() != null) return r.palette();
			return theme.palette();
		}

		List<Room> weightedOrder(List<Room> list) {
			double[] keys = new double[list.size()];
			Integer[] idx = new Integer[list.size()];
			for (int i = 0; i < list.size(); i++) {
				idx[i] = i;
				double u = 1.0 - rnd.nextDouble();
				keys[i] = -Math.log(u) / list.get(i).weight();
			}
			Arrays.sort(idx, Comparator.comparingDouble(i -> keys[i]));
			List<Room> out = new ArrayList<>(list.size());
			for (Integer i : idx) out.add(list.get(i));
			return out;
		}

		int[] shuffled(int n) {
			int[] a = new int[n];
			for (int i = 0; i < n; i++) a[i] = i;
			for (int i = n - 1; i > 0; i--) {
				int k = rnd.nextInt(i + 1);
				int t = a[i];
				a[i] = a[k];
				a[k] = t;
			}
			return a;
		}

		<T> void shuffle(List<T> list) {
			for (int i = list.size() - 1; i > 0; i--) {
				int k = rnd.nextInt(i + 1);
				T t = list.get(i);
				list.set(i, list.get(k));
				list.set(k, t);
			}
		}

		RoomLayout toLayout(long seed, int attemptsUsed, boolean fallback) {
			int[] remap = new int[nodes.size()];
			List<RoomLayout.PlacedRoom> placed = new ArrayList<>();
			for (int i = 0; i < nodes.size(); i++) {
				Node n = nodes.get(i);
				if (n.removed) {
					remap[i] = -1;
					continue;
				}
				remap[i] = placed.size();
				int sx = n.box.maxX() - n.box.minX() + 1, sz = n.box.maxZ() - n.box.minZ() + 1;
				placed.add(new RoomLayout.PlacedRoom(placed.size(), n.bp, n.palette, n.rot, n.x, n.y, n.z, sx, n.bp.sizeY(), sz, n.depth,
						n.parent < 0 ? -1 : n.parent, n.cap, n.cap ? Set.of() : n.room.tags()));
			}
			for (int i = 0; i < placed.size(); i++) {
				RoomLayout.PlacedRoom p = placed.get(i);
				if (p.parent() >= 0) {
					placed.set(i, new RoomLayout.PlacedRoom(p.index(), p.blueprint(), p.palette(), p.rotation(), p.x(), p.y(), p.z(), p.sizeX(), p.sizeY(),
							p.sizeZ(), p.depth(), remap[p.parent()], p.cap(), p.tags()));
				}
			}
			List<RoomLayout.Link> links = new ArrayList<>();
			for (Join j : joins) {
				if (remap[j.a()] < 0 || remap[j.b()] < 0) continue;
				links.add(new RoomLayout.Link(remap[j.a()], nodes.get(j.a()).conns.get(j.connA()).name(),
						remap[j.b()], nodes.get(j.b()).conns.get(j.connB()).name(), j.loop()));
			}
			return new RoomLayout(theme.id(), seed, placed, links, openEnds, attemptsUsed, fallback, fallback ? problems : List.of());
		}
	}
}
