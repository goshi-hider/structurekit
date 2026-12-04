package dev.goshi.structurekit.api.room;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Rot;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public record RoomLayout(Identifier themeId, long seed, List<PlacedRoom> rooms, List<Link> links, List<String> openEnds,
						 int attempts, boolean fallback, List<String> problems) {
	public RoomLayout {
		rooms = List.copyOf(rooms);
		links = List.copyOf(links);
		openEnds = List.copyOf(openEnds);
		problems = List.copyOf(problems);
	}

	public record PlacedRoom(int index, Blueprint blueprint, Palette palette, Rot rotation, int x, int y, int z,
							 int sizeX, int sizeY, int sizeZ, int depth, int parent, boolean cap, Set<String> tags) {
		public Box box() {
			return new Box(x, y, z, x + sizeX - 1, y + sizeY - 1, z + sizeZ - 1);
		}
	}

	public record Link(int a, String connectorA, int b, String connectorB, boolean loop) {}

	public int roomCount() {
		int n = 0;
		for (PlacedRoom r : rooms) if (!r.cap()) n++;
		return n;
	}

	public int countTag(String tag) {
		int n = 0;
		for (PlacedRoom r : rooms) if (!r.cap() && r.tags().contains(tag)) n++;
		return n;
	}

	public Box bounds() {
		int a = Integer.MAX_VALUE, b = Integer.MAX_VALUE, c = Integer.MAX_VALUE, d = Integer.MIN_VALUE, e = Integer.MIN_VALUE, f = Integer.MIN_VALUE;
		for (PlacedRoom r : rooms) {
			Box x = r.box();
			a = Math.min(a, x.minX()); b = Math.min(b, x.minY()); c = Math.min(c, x.minZ());
			d = Math.max(d, x.maxX()); e = Math.max(e, x.maxY()); f = Math.max(f, x.maxZ());
		}
		return new Box(a, b, c, d, e, f);
	}

	public List<String> describe() {
		List<String> out = new ArrayList<>();
		out.add("Theme " + themeId + " seed " + seed + ": " + roomCount() + " room(s), " + (rooms.size() - roomCount()) + " cap(s), "
				+ links.size() + " link(s), " + attempts + " attempt(s)" + (fallback ? ", FALLBACK" : ""));
		for (String p : problems) out.add("  unmet: " + p);
		for (PlacedRoom r : rooms) {
			out.add("  #" + r.index() + " " + (r.cap() ? "cap " : "") + r.blueprint().id() + " at " + r.x() + "," + r.y() + "," + r.z() + " rot " + r.rotation()
					+ " depth " + r.depth() + (r.parent() >= 0 ? " parent #" + r.parent() : " (start)") + (r.tags().isEmpty() ? "" : " tags " + r.tags()));
		}
		for (Link l : links) out.add("  link #" + l.a() + "." + l.connectorA() + " <-> #" + l.b() + "." + l.connectorB() + (l.loop() ? " (loop)" : ""));
		for (String o : openEnds) out.add("  open: " + o);
		return out;
	}
}
