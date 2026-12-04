package dev.goshi.structurekit.internal.structure;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.blueprint.SkRandom;
import dev.goshi.structurekit.api.room.RoomLayout;
import dev.goshi.structurekit.api.structure.Arrangement;
import dev.goshi.structurekit.api.structure.StructureDefinition;
import dev.goshi.structurekit.internal.room.RoomGenerator;

import java.util.ArrayList;
import java.util.List;

public final class LayoutPlanner {
	private LayoutPlanner() {
	}

	public record PlannedPiece(Blueprint blueprint, Palette palette, Rot rot, int x, int y, int z, long seed) {
		public int sizeX() { return rot.swapsAxes() ? blueprint.sizeZ() : blueprint.sizeX(); }

		public int sizeZ() { return rot.swapsAxes() ? blueprint.sizeX() : blueprint.sizeZ(); }

		public Box box() { return new Box(x, y, z, x + sizeX() - 1, y + blueprint.sizeY() - 1, z + sizeZ() - 1); }
	}

	public record Plan(List<PlannedPiece> pieces, Box bounds, RoomLayout rooms) {}

	public static Plan plan(StructureDefinition def, long seed, int budget) {
		SkRandom rnd = new SkRandom(seed);
		List<PlannedPiece> pieces = new ArrayList<>();
		RoomLayout rooms = null;
		switch (def.layoutKind()) {
			case BLUEPRINT -> {
				Rot rot = def.randomRotation() ? Rot.fromQuarterTurns(rnd.nextInt(4)) : Rot.NONE;
				pieces.add(new PlannedPiece(def.blueprint(), def.palette(), rot, 0, 0, 0, pieceSeed(seed, 0)));
			}
			case ARRANGEMENT -> {
				Rot turn = def.randomRotation() ? Rot.fromQuarterTurns(rnd.nextInt(4)) : Rot.NONE;
				List<Arrangement.Part> parts = def.arrangement().parts();
				int w = 0, d = 0;
				for (Arrangement.Part p : parts) {
					w = Math.max(w, p.x() + sx(p.blueprint(), p.rotation()));
					d = Math.max(d, p.z() + sz(p.blueprint(), p.rotation()));
				}
				for (int i = 0; i < parts.size(); i++) {
					Arrangement.Part p = parts.get(i);
					int[] a = Blueprint.transformCell(w, d, p.x(), 0, p.z(), turn, Mirror.NONE);
					int[] b = Blueprint.transformCell(w, d, p.x() + sx(p.blueprint(), p.rotation()) - 1, 0, p.z() + sz(p.blueprint(), p.rotation()) - 1, turn, Mirror.NONE);
					Palette pal = p.palette() != null ? p.palette() : def.palette();
					pieces.add(new PlannedPiece(p.blueprint(), pal, p.rotation().then(turn), Math.min(a[0], b[0]), p.y(), Math.min(a[2], b[2]), pieceSeed(seed, i)));
				}
				PlannedPiece s = pieces.get(0);
				int ox = s.x(), oy = s.y(), oz = s.z();
				pieces.replaceAll(q -> new PlannedPiece(q.blueprint(), q.palette(), q.rot(), q.x() - ox, q.y() - oy, q.z() - oz, q.seed()));
			}
			case THEME -> {
				rooms = RoomGenerator.generate(def.theme(), seed, budget);
				for (RoomLayout.PlacedRoom r : rooms.rooms()) {
					Palette pal = r.palette() != null ? r.palette() : def.palette();
					pieces.add(new PlannedPiece(r.blueprint(), pal, r.rotation(), r.x(), r.y(), r.z(), pieceSeed(seed, r.index())));
				}
			}
		}
		return new Plan(List.copyOf(pieces), union(pieces), rooms);
	}

	public static Plan plan(RoomLayout layout, long seed) {
		List<PlannedPiece> pieces = new ArrayList<>();
		for (RoomLayout.PlacedRoom r : layout.rooms()) {
			pieces.add(new PlannedPiece(r.blueprint(), r.palette(), r.rotation(), r.x(), r.y(), r.z(), pieceSeed(seed, r.index())));
		}
		return new Plan(List.copyOf(pieces), union(pieces), layout);
	}

	public static Plan rotate(Plan plan, Rot turn) {
		if (turn == Rot.NONE) return plan;
		Box b = plan.bounds();
		int w = b.maxX() - b.minX() + 1, d = b.maxZ() - b.minZ() + 1;
		List<PlannedPiece> out = new ArrayList<>(plan.pieces().size());
		for (PlannedPiece p : plan.pieces()) {
			Box q = p.box();
			int[] a = Blueprint.transformCell(w, d, q.minX() - b.minX(), 0, q.minZ() - b.minZ(), turn, Mirror.NONE);
			int[] c = Blueprint.transformCell(w, d, q.maxX() - b.minX(), 0, q.maxZ() - b.minZ(), turn, Mirror.NONE);
			out.add(new PlannedPiece(p.blueprint(), p.palette(), p.rot().then(turn), Math.min(a[0], c[0]), p.y(), Math.min(a[2], c[2]), p.seed()));
		}
		PlannedPiece s = out.get(0);
		int ox = s.x(), oz = s.z(), oy = plan.pieces().get(0).y();
		out.replaceAll(q -> new PlannedPiece(q.blueprint(), q.palette(), q.rot(), q.x() - ox, q.y() - oy, q.z() - oz, q.seed()));
		return new Plan(List.copyOf(out), union(out), plan.rooms());
	}

	static long pieceSeed(long seed, int index) {
		return SkRandom.hash(seed, index, 0, 0, 0x91ECE);
	}

	private static int sx(Blueprint bp, Rot r) { return r.swapsAxes() ? bp.sizeZ() : bp.sizeX(); }

	private static int sz(Blueprint bp, Rot r) { return r.swapsAxes() ? bp.sizeX() : bp.sizeZ(); }

	private static Box union(List<PlannedPiece> pieces) {
		int a = Integer.MAX_VALUE, b = Integer.MAX_VALUE, c = Integer.MAX_VALUE, d = Integer.MIN_VALUE, e = Integer.MIN_VALUE, f = Integer.MIN_VALUE;
		for (PlannedPiece p : pieces) {
			Box x = p.box();
			a = Math.min(a, x.minX()); b = Math.min(b, x.minY()); c = Math.min(c, x.minZ());
			d = Math.max(d, x.maxX()); e = Math.max(e, x.maxY()); f = Math.max(f, x.maxZ());
		}
		return new Box(a, b, c, d, e, f);
	}
}
