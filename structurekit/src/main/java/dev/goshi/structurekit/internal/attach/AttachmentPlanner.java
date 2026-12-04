package dev.goshi.structurekit.internal.attach;

import dev.goshi.structurekit.api.attach.Anchor;
import dev.goshi.structurekit.api.attach.Attachment;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Connector;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.blueprint.SkRandom;
import dev.goshi.structurekit.api.blueprint.TerrainOptions;

import java.util.ArrayList;
import java.util.List;

public final class AttachmentPlanner {
	private AttachmentPlanner() {
	}

	public record ExistingPiece(String type, Box box) {}

	public interface Env {
		int surfaceY(int x, int z);

		boolean allowed(Attachment attachment, int x, int y, int z);
	}

	public record Placement(Attachment attachment, Blueprint blueprint, Palette palette, Rot rot, int x, int y, int z, long seed, Box bounds) {}

	public static List<Placement> plan(List<Attachment> attachments, List<ExistingPiece> pieces, Box structureBox, Box reach, long seed, Env env) {
		List<Box> taken = new ArrayList<>();
		List<Placement> out = new ArrayList<>();
		for (Attachment a : attachments) {
			SkRandom rnd = new SkRandom(SkRandom.mix(seed ^ SkRandom.mix(a.id().toString().hashCode() * 0x9E3779B97F4A7C15L)));
			if (rnd.nextDouble() >= a.chance()) continue;
			int copies = rnd.nextInt(a.min(), a.max());
			List<ExistingPiece> anchors = anchors(a, pieces);
			if (a.anchor() instanceof Anchor.Piece && anchors.isEmpty()) continue;
			for (int n = 0; n < copies; n++) {
				for (int t = 0; t < a.attempts(); t++) {
					Placement p = candidate(a, rnd, anchors, pieces, structureBox, env, out.size());
					if (p == null || !reach.contains(p.bounds()) || collides(p, a, pieces, taken)) continue;
					int cx = (p.bounds().minX() + p.bounds().maxX()) / 2, cz = (p.bounds().minZ() + p.bounds().maxZ()) / 2;
					if (a.condition() != null && !env.allowed(a, cx, p.y(), cz)) continue;
					taken.add(p.bounds());
					out.add(p);
					break;
				}
			}
		}
		return out;
	}

	private static List<ExistingPiece> anchors(Attachment a, List<ExistingPiece> pieces) {
		if (!(a.anchor() instanceof Anchor.Piece pa)) return List.of();
		if (pa.pieceTypes().isEmpty()) return pieces;
		List<ExistingPiece> out = new ArrayList<>();
		for (ExistingPiece p : pieces) if (pa.pieceTypes().contains(p.type())) out.add(p);
		return out;
	}

	private static Placement candidate(Attachment a, SkRandom rnd, List<ExistingPiece> anchors, List<ExistingPiece> pieces, Box s, Env env, int index) {
		Blueprint bp = pick(a, rnd);
		Rot rot = Rot.values()[rnd.nextInt(4)];
		int sx = rot.swapsAxes() ? bp.sizeZ() : bp.sizeX(), sy = bp.sizeY(), sz = rot.swapsAxes() ? bp.sizeX() : bp.sizeZ();
		long pieceSeed = rnd.nextLong();
		int x, y, z;
		switch (a.anchor()) {
			case Anchor.Piece pa -> {
				ExistingPiece host = anchors.get(rnd.nextInt(anchors.size()));
				Box h = host.box();
				List<Connector> cons = bp.connectors(rot, Mirror.NONE);
				if (!cons.isEmpty()) {
					Connector c = cons.get(0);
					Facing f = c.facing();
					if (!f.horizontal()) return null;
					boolean alongX = f == Facing.NORTH || f == Facing.SOUTH;
					int lo = (alongX ? h.minX() : h.minZ()) + 1, hi = (alongX ? h.maxX() : h.maxZ()) - 1 - (c.width() - 1);
					if (hi < lo) return null;
					int along = rnd.nextInt(lo, hi);
					int out = pa.throughWall() ? 0 : 1;
					int wall = switch (f) {
						case NORTH -> h.maxZ() + out;
						case SOUTH -> h.minZ() - out;
						case EAST -> h.minX() - out;
						default -> h.maxX() + out;
					};
					int cwx = alongX ? along : wall, cwz = alongX ? wall : along;
					int cwy = h.minY() + 1 + pa.yOffset();
					x = cwx - c.x();
					y = cwy - c.y();
					z = cwz - c.z();
				} else {
					Facing side = Facing.values()[rnd.nextInt(4)];
					y = h.minY() + pa.yOffset();
					int[] xz = beside(rnd, h, side, sx, sz, 0);
					x = xz[0];
					z = xz[1];
				}
			}
			case Anchor.Outside o -> {
				Facing side = Facing.values()[rnd.nextInt(4)];
				int[] xz = beside(rnd, s, side, sx, sz, o.gap());
				x = xz[0];
				z = xz[1];
				if (o.onSurface()) {
					int a1 = env.surfaceY(x, z), a2 = env.surfaceY(x + sx - 1, z), a3 = env.surfaceY(x, z + sz - 1), a4 = env.surfaceY(x + sx - 1, z + sz - 1);
					y = Math.min(Math.min(a1, a2), Math.min(a3, a4)) - bp.terrain().buryDepth();
				} else {
					y = s.minY();
				}
			}
			case Anchor.OnTop t -> {
				int spanX = (s.maxX() - s.minX() + 1) - sx, spanZ = (s.maxZ() - s.minZ() + 1) - sz;
				x = s.minX() + (spanX > 0 ? rnd.nextInt(spanX + 1) : spanX / 2);
				z = s.minZ() + (spanZ > 0 ? rnd.nextInt(spanZ + 1) : spanZ / 2);
				y = s.maxY() + 1;
			}
		}
		TerrainOptions to = bp.terrain();
		int below = to.foundation() != null ? to.foundationMaxDepth() : 0, above = Math.max(0, to.clearExtraHeight());
		Box bounds = new Box(x, y - below, z, x + sx - 1, y + sy - 1 + above, z + sz - 1);
		return new Placement(a, bp, a.palette(), rot, x, y, z, pieceSeed, bounds);
	}

	private static int[] beside(SkRandom rnd, Box b, Facing side, int sx, int sz, int gap) {
		return switch (side) {
			case NORTH -> new int[]{slide(rnd, b.minX(), b.maxX(), sx), b.minZ() - gap - sz};
			case SOUTH -> new int[]{slide(rnd, b.minX(), b.maxX(), sx), b.maxZ() + gap + 1};
			case WEST -> new int[]{b.minX() - gap - sx, slide(rnd, b.minZ(), b.maxZ(), sz)};
			default -> new int[]{b.maxX() + gap + 1, slide(rnd, b.minZ(), b.maxZ(), sz)};
		};
	}

	private static int slide(SkRandom rnd, int lo, int hi, int size) {
		int len = hi - lo + 1, overlap = Math.max(1, Math.min(len, size) / 2);
		int min = lo - size + overlap, max = hi - overlap + 1;
		return max <= min ? min : rnd.nextInt(min, max);
	}

	private static Blueprint pick(Attachment a, SkRandom rnd) {
		int total = 0;
		for (Attachment.Option o : a.options()) total += o.weight();
		int r = rnd.nextInt(total);
		for (Attachment.Option o : a.options()) {
			r -= o.weight();
			if (r < 0) return o.blueprint();
		}
		return a.options().get(0).blueprint();
	}

	private static boolean collides(Placement p, Attachment a, List<ExistingPiece> pieces, List<Box> taken) {
		for (Box t : taken) if (t.intersection(p.bounds()) != null) return true;
		Facing f = null;
		if (a.anchor() instanceof Anchor.Piece pa && pa.throughWall()) {
			List<Connector> cons = p.blueprint().connectors(p.rot(), Mirror.NONE);
			if (!cons.isEmpty()) f = cons.get(0).facing();
		}
		for (ExistingPiece e : pieces) {
			Box i = e.box().intersection(p.bounds());
			if (i == null) continue;
			if (f == null) return true;
			boolean thin = switch (f) {
				case NORTH -> i.minZ() == p.z() && i.maxZ() == p.z();
				case SOUTH -> i.minZ() == p.z() + sz(p) - 1 && i.maxZ() == i.minZ();
				case WEST -> i.minX() == p.x() && i.maxX() == p.x();
				case EAST -> i.minX() == p.x() + sx(p) - 1 && i.maxX() == i.minX();
				default -> false;
			};
			if (!thin) return true;
		}
		return false;
	}

	private static int sx(Placement p) {
		return p.rot().swapsAxes() ? p.blueprint().sizeZ() : p.blueprint().sizeX();
	}

	private static int sz(Placement p) {
		return p.rot().swapsAxes() ? p.blueprint().sizeX() : p.blueprint().sizeZ();
	}
}
