package dev.goshi.structurekit.api.blueprint;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Palette {
	private static final Map<Identifier, Palette> REGISTRY = new ConcurrentHashMap<>();

	private record Entry(BlockDef def, int weight) {}

	private final Identifier id;
	private final Palette parent;
	private final Map<Role, Entry[]> entries;

	private Palette(Identifier id, Palette parent, Map<Role, Entry[]> entries) {
		this.id = id;
		this.parent = parent;
		this.entries = entries;
	}

	public Identifier id() { return id; }

	public static Builder builder(Identifier id) { return new Builder(id); }

	public static Palette byId(Identifier id) {
		Palettes.ensureLoaded();
		return REGISTRY.get(id);
	}

	public static java.util.Set<Identifier> registeredIds() {
		Palettes.ensureLoaded();
		return java.util.Collections.unmodifiableSet(REGISTRY.keySet());
	}

	private Entry[] lookup(Role role) {
		for (Palette p = this; p != null; p = p.parent) {
			Entry[] e = p.entries.get(role);
			if (e != null) return e;
		}
		return null;
	}

	public boolean defines(Role role) { return lookup(role) != null; }

	public BlockDef resolve(Role role, long hash) {
		for (Role r = role; r != null; r = r.fallback()) {
			Entry[] e = lookup(r);
			if (e == null) continue;
			if (e.length == 1) return e[0].def;
			int total = 0;
			for (Entry x : e) total += x.weight;
			int pick = (int) ((hash >>> 1) % total);
			for (Entry x : e) {
				pick -= x.weight;
				if (pick < 0) return x.def;
			}
		}
		throw new BlueprintException("Palette " + id + " has no block for role '" + role.name() + "' (and no fallback role is defined)");
	}

	public static final class Builder {
		private final Identifier id;
		private Palette parent;
		private final Map<Role, List<Entry>> map = new HashMap<>();

		private Builder(Identifier id) { this.id = id; }

		public Builder parent(Palette parent) { this.parent = parent; return this; }

		public Builder put(Role role, String block) { return put(role, BlockDef.of(block)); }

		public Builder put(Role role, BlockDef block) {
			List<Entry> l = new ArrayList<>();
			l.add(new Entry(block, 1));
			map.put(role, l);
			return this;
		}

		public Builder variant(Role role, String block, int weight) {
			if (weight <= 0) throw new BlueprintException("Palette " + id + ": weight must be positive for " + role.name());
			map.computeIfAbsent(role, k -> new ArrayList<>()).add(new Entry(BlockDef.of(block), weight));
			return this;
		}

		public Palette build() {
			Map<Role, Entry[]> m = new HashMap<>();
			for (Map.Entry<Role, List<Entry>> e : map.entrySet()) m.put(e.getKey(), e.getValue().toArray(new Entry[0]));
			return new Palette(id, parent, m);
		}

		public Palette register() {
			Palette p = build();
			if (REGISTRY.putIfAbsent(id, p) != null) throw new BlueprintException("Palette " + id + " is already registered");
			return p;
		}
	}
}
