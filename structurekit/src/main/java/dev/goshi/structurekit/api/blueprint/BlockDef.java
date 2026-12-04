package dev.goshi.structurekit.api.blueprint;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

public final class BlockDef implements BlockSource {
	public static final BlockDef AIR = new BlockDef("minecraft:air", Map.of());

	private final String id;
	private final Map<String, String> props;
	private final int hash;

	private BlockDef(String id, Map<String, String> props) {
		this.id = id;
		this.props = props;
		this.hash = 31 * id.hashCode() + props.hashCode();
	}

	public static BlockDef of(String spec) {
		String s = spec.trim();
		int br = s.indexOf('[');
		String id = br < 0 ? s : s.substring(0, br).trim();
		if (id.isEmpty()) throw new BlueprintException("Empty block id in '" + spec + "'");
		if (id.indexOf(':') < 0) id = "minecraft:" + id;
		TreeMap<String, String> p = new TreeMap<>();
		if (br >= 0) {
			if (!s.endsWith("]")) throw new BlueprintException("Unterminated property list in '" + spec + "'");
			String body = s.substring(br + 1, s.length() - 1).trim();
			if (!body.isEmpty()) {
				for (String kv : body.split(",")) {
					int eq = kv.indexOf('=');
					if (eq <= 0) throw new BlueprintException("Bad property '" + kv + "' in '" + spec + "'");
					p.put(kv.substring(0, eq).trim(), kv.substring(eq + 1).trim());
				}
			}
		}
		return new BlockDef(id, Collections.unmodifiableMap(p));
	}

	public static BlockDef of(String id, String... kv) {
		if ((kv.length & 1) != 0) throw new BlueprintException("Property list for '" + id + "' must be name/value pairs");
		BlockDef d = of(id);
		for (int i = 0; i < kv.length; i += 2) d = d.with(kv[i], kv[i + 1]);
		return d;
	}

	public String id() { return id; }

	public String path() { return id.substring(id.indexOf(':') + 1); }

	public Map<String, String> properties() { return props; }

	public boolean has(String property) { return props.containsKey(property); }

	public String get(String property) { return props.get(property); }

	public BlockDef with(String property, String value) {
		TreeMap<String, String> p = new TreeMap<>(props);
		p.put(property, value);
		return new BlockDef(id, Collections.unmodifiableMap(p));
	}

	public BlockDef with(String property, boolean value) { return with(property, Boolean.toString(value)); }

	public BlockDef with(String property, int value) { return with(property, Integer.toString(value)); }

	public BlockDef without(String property) {
		if (!props.containsKey(property)) return this;
		TreeMap<String, String> p = new TreeMap<>(props);
		p.remove(property);
		return new BlockDef(id, Collections.unmodifiableMap(p));
	}

	public BlockDef withId(String newId) {
		return new BlockDef(newId.indexOf(':') < 0 ? "minecraft:" + newId : newId, props);
	}

	public boolean isAir() {
		return id.equals("minecraft:air") || id.equals("minecraft:cave_air") || id.equals("minecraft:void_air");
	}

	@Override
	public BlockDef resolve(BuildContext ctx, int x, int y, int z) {
		return this;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof BlockDef d && d.hash == hash && d.id.equals(id) && d.props.equals(props);
	}

	@Override
	public int hashCode() { return hash; }

	@Override
	public String toString() {
		if (props.isEmpty()) return id;
		StringBuilder sb = new StringBuilder(id).append('[');
		boolean first = true;
		for (Map.Entry<String, String> e : props.entrySet()) {
			if (!first) sb.append(',');
			first = false;
			sb.append(e.getKey()).append('=').append(e.getValue());
		}
		return sb.append(']').toString();
	}
}
