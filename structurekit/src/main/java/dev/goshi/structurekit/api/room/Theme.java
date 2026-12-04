package dev.goshi.structurekit.api.room;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Connector;
import dev.goshi.structurekit.api.blueprint.Palette;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Theme {
	public static final int MAX_ROOMS_LIMIT = 512;
	public static final int MAX_RADIUS_LIMIT = 112;

	public record TagRule(String tag, Count count) {}

	private final Identifier id;
	private final List<Room> starts;
	private final List<Room> rooms;
	private final List<Blueprint> caps;
	private final int minRooms, maxRooms, maxDepth, maxBranching, minDy, maxDy, maxRadius;
	private final Integer retryBudget;
	private final boolean loops;
	private final List<TagRule> rules;
	private final Palette palette;

	private Theme(Builder b) {
		this.id = b.id;
		this.starts = List.copyOf(b.starts);
		this.rooms = List.copyOf(b.rooms);
		this.caps = List.copyOf(b.caps);
		this.minRooms = b.minRooms;
		this.maxRooms = b.maxRooms;
		this.maxDepth = b.maxDepth;
		this.maxBranching = b.maxBranching;
		this.minDy = b.minDy;
		this.maxDy = b.maxDy;
		this.maxRadius = b.maxRadius;
		this.retryBudget = b.retryBudget;
		this.loops = b.loops;
		this.rules = List.copyOf(b.rules.values());
		this.palette = b.palette;
	}

	public static Builder builder(Identifier id) {
		return new Builder(id);
	}

	public Identifier id() { return id; }
	public List<Room> starts() { return starts; }
	public List<Room> rooms() { return rooms; }
	public List<Blueprint> caps() { return caps; }
	public int minRooms() { return minRooms; }
	public int maxRooms() { return maxRooms; }
	public int maxDepth() { return maxDepth; }
	public int maxBranching() { return maxBranching; }
	public int minDy() { return minDy; }
	public int maxDy() { return maxDy; }
	public int maxRadius() { return maxRadius; }
	public Integer retryBudget() { return retryBudget; }
	public boolean loops() { return loops; }
	public List<TagRule> rules() { return rules; }
	public Palette palette() { return palette; }

	public static final class Builder {
		private final Identifier id;
		private final List<Room> starts = new ArrayList<>();
		private final List<Room> rooms = new ArrayList<>();
		private final List<Blueprint> caps = new ArrayList<>();
		private final Map<String, TagRule> rules = new LinkedHashMap<>();
		private int minRooms = 5, maxRooms = 20, maxDepth = 8, maxBranching = 4, minDy = -64, maxDy = 64, maxRadius = 96;
		private Integer retryBudget;
		private boolean loops;
		private Palette palette;

		private Builder(Identifier id) {
			this.id = id;
		}

		public Builder start(Blueprint blueprint, RoomOption... options) {
			starts.add(Room.of(blueprint, options));
			return this;
		}

		public Builder room(Blueprint blueprint, RoomOption... options) {
			rooms.add(Room.of(blueprint, options));
			return this;
		}

		public Builder rooms(int min, int max) {
			this.minRooms = min;
			this.maxRooms = max;
			return this;
		}

		public Builder minRooms(int min) { this.minRooms = min; return this; }

		public Builder maxRooms(int max) { this.maxRooms = max; return this; }

		public Builder maxDepth(int depth) { this.maxDepth = depth; return this; }

		public Builder maxBranching(int branching) { this.maxBranching = branching; return this; }

		public Builder required(String tag, Count count) {
			if (tag == null || count == null) throw fail("required", "tag and count must not be null");
			rules.put(tag, new TagRule(tag, count));
			return this;
		}

		public Builder tagCount(String tag, Count count) {
			return required(tag, count);
		}

		public Builder capDeadEnds(Blueprint... capBlueprints) {
			for (Blueprint b : capBlueprints) caps.add(b);
			return this;
		}

		public Builder allowLoops() {
			this.loops = true;
			return this;
		}

		public Builder verticalRange(int minDy, int maxDy) {
			this.minDy = minDy;
			this.maxDy = maxDy;
			return this;
		}

		public Builder maxRadius(int radius) { this.maxRadius = radius; return this; }

		public Builder retryBudget(int budget) { this.retryBudget = budget; return this; }

		public Builder palette(Palette palette) { this.palette = palette; return this; }

		public Theme build() {
			if (id == null) throw new ThemeException("A theme needs an id");
			List<Room> all = new ArrayList<>(starts);
			all.addAll(rooms);
			if (rooms.isEmpty() && starts.isEmpty()) throw fail("rooms", "has no rooms; add some with room(...)");
			for (Room r : all) {
				if (r.blueprint() == null) throw fail("rooms", "has a room with a null blueprint");
				String name = "room " + r.blueprint().id();
				if (r.blueprint().connectors().isEmpty()) throw fail(name, "has no connectors; rooms join through connectors");
				if (r.weight() < 1 || r.weight() > 1000) throw fail(name, "weight must be 1..1000, got " + r.weight());
				if (r.min() < 0 || r.max() < r.min()) throw fail(name, "count limits need 0 <= min <= max, got " + r.min() + ".." + r.max());
			}
			if (starts.isEmpty()) {
				for (Room r : rooms) if (r.hasTag("entrance")) starts.add(r);
				if (starts.isEmpty()) throw fail("start", "has no start room: call start(...) or tag a room \"entrance\"");
			}
			if (minRooms < 1) throw fail("minRooms", "must be at least 1, got " + minRooms);
			if (maxRooms < minRooms) throw fail("maxRooms", "(" + maxRooms + ") must be at least minRooms (" + minRooms + ")");
			if (maxRooms > MAX_ROOMS_LIMIT) throw fail("maxRooms", "must be at most " + MAX_ROOMS_LIMIT + ", got " + maxRooms);
			if (maxDepth < 1) throw fail("maxDepth", "must be at least 1, got " + maxDepth);
			if (maxBranching < 1) throw fail("maxBranching", "must be at least 1, got " + maxBranching);
			if (minDy > 0 || maxDy < 0) throw fail("verticalRange", "must contain 0 (the start room), got " + minDy + ".." + maxDy);
			if (maxRadius < 8 || maxRadius > MAX_RADIUS_LIMIT) throw fail("maxRadius", "must be 8.." + MAX_RADIUS_LIMIT + ", got " + maxRadius);
			if (retryBudget != null && (retryBudget < 1 || retryBudget > 1000)) throw fail("retryBudget", "must be 1..1000, got " + retryBudget);

			int requiredMin = 0;
			for (TagRule rule : rules.values()) {
				int possible = 0;
				boolean any = false;
				for (Room r : all) {
					if (!r.hasTag(rule.tag())) continue;
					any = true;
					possible = (int) Math.min((long) possible + r.max(), Integer.MAX_VALUE);
				}
				if (!any) throw fail("required(" + rule.tag() + ")", "no room carries the tag \"" + rule.tag() + "\"");
				if (possible < rule.count().min()) {
					throw fail("required(" + rule.tag() + ")", "needs " + rule.count() + " but the rooms tagged \"" + rule.tag() + "\" allow at most " + possible);
				}
				requiredMin += rule.count().min();
			}
			if (requiredMin > maxRooms) throw fail("required", "rules need at least " + requiredMin + " rooms but maxRooms is " + maxRooms);
			int roomMins = 0;
			for (Room r : rooms) roomMins += r.min();
			if (roomMins > maxRooms) throw fail("rooms", "per-room minimums add up to " + roomMins + ", more than maxRooms (" + maxRooms + ")");

			for (Room r : all) {
				for (Connector c : r.blueprint().connectors()) {
					if (!joinsAny(c, rooms)) {
						throw fail("room " + r.blueprint().id(), "connector '" + c.name() + "' (" + c.type().id() + ", " + c.width() + "x" + c.height()
								+ ") fits no connector of any attachable room (same size and compatible type needed)");
					}
				}
			}
			for (Blueprint cap : caps) {
				if (cap == null) throw fail("capDeadEnds", "got a null blueprint");
				if (cap.connectors().isEmpty()) throw fail("capDeadEnds", "cap " + cap.id() + " has no connector");
			}
			return new Theme(this);
		}

		private static boolean joinsAny(Connector c, List<Room> candidates) {
			for (Room r : candidates) {
				for (Connector o : r.blueprint().connectors()) {
					if (c.type().compatibleWith(o.type()) && c.width() == o.width() && c.height() == o.height()) return true;
				}
			}
			return false;
		}

		private ThemeException fail(String field, String message) {
			return new ThemeException("Theme " + id + ": " + field + ": " + message);
		}
	}
}
