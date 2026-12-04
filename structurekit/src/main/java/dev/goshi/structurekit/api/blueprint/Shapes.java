package dev.goshi.structurekit.api.blueprint;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Shapes {
	private static final Set<String> DYES = Set.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
			"gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

	private Shapes() {
	}

	private static int lo(int a, int b) { return Math.min(a, b); }
	private static int hi(int a, int b) { return Math.max(a, b); }

	public static void fill(BuildContext c, int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) {
		for (int y = lo(y1, y2); y <= hi(y1, y2); y++)
			for (int z = lo(z1, z2); z <= hi(z1, z2); z++)
				for (int x = lo(x1, x2); x <= hi(x1, x2); x++)
					c.set(x, y, z, b);
	}

	public static void clear(BuildContext c, int x1, int y1, int z1, int x2, int y2, int z2) {
		fill(c, x1, y1, z1, x2, y2, z2, BlockDef.AIR);
	}

	public static void shell(BuildContext c, int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) {
		int ax = lo(x1, x2), bx = hi(x1, x2), ay = lo(y1, y2), by = hi(y1, y2), az = lo(z1, z2), bz = hi(z1, z2);
		for (int y = ay; y <= by; y++)
			for (int z = az; z <= bz; z++)
				for (int x = ax; x <= bx; x++)
					if (x == ax || x == bx || y == ay || y == by || z == az || z == bz) c.set(x, y, z, b);
	}

	public static void hollowBox(BuildContext c, int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) {
		int ax = lo(x1, x2), bx = hi(x1, x2), ay = lo(y1, y2), by = hi(y1, y2), az = lo(z1, z2), bz = hi(z1, z2);
		if (bx - ax >= 2 && by - ay >= 2 && bz - az >= 2) clear(c, ax + 1, ay + 1, az + 1, bx - 1, by - 1, bz - 1);
		shell(c, ax, ay, az, bx, by, bz, b);
	}

	public static void walls(BuildContext c, int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) {
		int ax = lo(x1, x2), bx = hi(x1, x2), az = lo(z1, z2), bz = hi(z1, z2);
		for (int y = lo(y1, y2); y <= hi(y1, y2); y++)
			for (int z = az; z <= bz; z++)
				for (int x = ax; x <= bx; x++)
					if (x == ax || x == bx || z == az || z == bz) c.set(x, y, z, b);
	}

	public static void layerFlat(BuildContext c, int y, int x1, int z1, int x2, int z2, BlockSource b) {
		fill(c, x1, y, z1, x2, y, z2, b);
	}

	public static void pillar(BuildContext c, int x, int y1, int y2, int z, BlockSource b) {
		for (int y = lo(y1, y2); y <= hi(y1, y2); y++) c.setWith(x, y, z, b, "axis", "y");
	}

	public static void beam(BuildContext c, int x1, int y, int z1, int x2, int z2, BlockSource b) {
		if (x1 != x2 && z1 != z2) throw new BlueprintException("Blueprint " + c.blueprintId() + ": beam must run along one axis");
		String axis = x1 != x2 ? "x" : "z";
		for (int z = lo(z1, z2); z <= hi(z1, z2); z++)
			for (int x = lo(x1, x2); x <= hi(x1, x2); x++)
				c.setWith(x, y, z, b, "axis", axis);
	}

	public static void line(BuildContext c, int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) {
		int dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
		int n = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
		if (n == 0) {
			c.set(x1, y1, z1, b);
			return;
		}
		for (int i = 0; i <= n; i++) {
			c.set((int) Math.round(x1 + (double) dx * i / n), (int) Math.round(y1 + (double) dy * i / n),
					(int) Math.round(z1 + (double) dz * i / n), b);
		}
	}

	public static void stairs(BuildContext c, int x, int y, int z, Facing facing, BlockSource b, boolean upsideDown) {
		requireHorizontal(c, facing, "stairs");
		c.setWith(x, y, z, b, "facing", facing.getName(), "half", upsideDown ? "top" : "bottom");
	}

	public static void stairRun(BuildContext c, int x, int y, int z, Facing direction, int length, BlockSource b) {
		requireHorizontal(c, direction, "stairRun");
		for (int i = 0; i < length; i++) stairs(c, x + direction.dx() * i, y + i, z + direction.dz() * i, direction, b, false);
	}

	public static void slab(BuildContext c, int x, int y, int z, SlabType type, BlockSource b) {
		c.setWith(x, y, z, b, "type", type.value());
	}

	public static void door(BuildContext c, int x, int y, int z, Facing facing, boolean rightHinge, boolean open, BlockSource b) {
		requireHorizontal(c, facing, "door");
		String hinge = rightHinge ? "right" : "left";
		c.setWith(x, y, z, b, "facing", facing.getName(), "half", "lower", "hinge", hinge, "open", Boolean.toString(open));
		c.setWith(x, y + 1, z, b, "facing", facing.getName(), "half", "upper", "hinge", hinge, "open", Boolean.toString(open));
	}

	public static void window(BuildContext c, int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) {
		fill(c, x1, y1, z1, x2, y2, z2, b);
	}

	public static void windowRow(BuildContext c, int x, int y, int z, Facing along, int count, int gap, int width, int height, BlockSource b) {
		requireHorizontal(c, along, "windowRow");
		int stride = width + gap;
		for (int i = 0; i < count; i++) {
			int sx = x + along.dx() * stride * i, sz = z + along.dz() * stride * i;
			int ex = sx + along.dx() * (width - 1), ez = sz + along.dz() * (width - 1);
			fill(c, sx, y, sz, ex, y + height - 1, ez, b);
		}
	}

	public static void ladder(BuildContext c, int x, int y1, int y2, int z, Facing facing) {
		requireHorizontal(c, facing, "ladder");
		for (int y = lo(y1, y2); y <= hi(y1, y2); y++) c.set(x, y, z, BlockDef.of("minecraft:ladder", "facing", facing.getName()));
	}

	public static void torch(BuildContext c, int x, int y, int z) { c.set(x, y, z, BlockDef.of("minecraft:torch")); }

	public static void wallTorch(BuildContext c, int x, int y, int z, Facing facing) {
		requireHorizontal(c, facing, "wallTorch");
		c.set(x, y, z, BlockDef.of("minecraft:wall_torch", "facing", facing.getName()));
	}

	public static void lantern(BuildContext c, int x, int y, int z, boolean hanging) {
		c.setWith(x, y, z, Role.LIGHT, "hanging", Boolean.toString(hanging));
	}

	public static void bed(BuildContext c, int x, int y, int z, Facing facing, String color) {
		requireHorizontal(c, facing, "bed");
		if (!DYES.contains(color)) throw new BlueprintException("Blueprint " + c.blueprintId() + ": unknown bed colour '" + color + "'");
		BlockDef base = BlockDef.of("minecraft:" + color + "_bed", "facing", facing.getName());
		c.set(x, y, z, base.with("part", "foot"));
		c.set(x + facing.dx(), y, z + facing.dz(), base.with("part", "head"));
	}

	public static void sign(BuildContext c, int x, int y, int z, int rotation, String... lines) {
		c.setWith(x, y, z, Role.SIGN, "rotation", Integer.toString(((rotation % 16) + 16) % 16));
		c.blockEntity(x, y, z, new BlockEntityData.Sign(List.of(lines), List.of(), false));
	}

	public static void wallSign(BuildContext c, int x, int y, int z, Facing facing, String... lines) {
		requireHorizontal(c, facing, "wallSign");
		c.setWith(x, y, z, Role.WALL_SIGN, "facing", facing.getName());
		c.blockEntity(x, y, z, new BlockEntityData.Sign(List.of(lines), List.of(), false));
	}

	public static void banner(BuildContext c, int x, int y, int z, int rotation, String color) {
		if (!DYES.contains(color)) throw new BlueprintException("Blueprint " + c.blueprintId() + ": unknown banner colour '" + color + "'");
		c.set(x, y, z, BlockDef.of("minecraft:" + color + "_banner", "rotation", Integer.toString(((rotation % 16) + 16) % 16)));
	}

	public static void wallBanner(BuildContext c, int x, int y, int z, Facing facing, String color) {
		requireHorizontal(c, facing, "wallBanner");
		if (!DYES.contains(color)) throw new BlueprintException("Blueprint " + c.blueprintId() + ": unknown banner colour '" + color + "'");
		c.set(x, y, z, BlockDef.of("minecraft:" + color + "_wall_banner", "facing", facing.getName()));
	}

	private static boolean inSphere(double dx, double dy, double dz, double r) {
		return dx * dx + dy * dy + dz * dz <= r * r + r;
	}

	public static void sphere(BuildContext c, int cx, int cy, int cz, int r, BlockSource b, boolean hollow) {
		round(c, cx, cy, cz, r, b, hollow, false);
	}

	public static void dome(BuildContext c, int cx, int cy, int cz, int r, BlockSource b, boolean hollow) {
		round(c, cx, cy, cz, r, b, hollow, true);
	}

	private static void round(BuildContext c, int cx, int cy, int cz, int r, BlockSource b, boolean hollow, boolean upperOnly) {
		if (r < 0) throw new BlueprintException("Blueprint " + c.blueprintId() + ": radius must not be negative");
		for (int dy = upperOnly ? 0 : -r; dy <= r; dy++)
			for (int dz = -r; dz <= r; dz++)
				for (int dx = -r; dx <= r; dx++) {
					if (!inSphere(dx, dy, dz, r)) continue;
					if (hollow && r >= 1 && inSphere(dx, dy, dz, r - 1)) continue;
					c.set(cx + dx, cy + dy, cz + dz, b);
				}
	}

	public static void cylinder(BuildContext c, int cx, int y1, int y2, int cz, int r, BlockSource b, boolean hollow) {
		if (r < 0) throw new BlueprintException("Blueprint " + c.blueprintId() + ": radius must not be negative");
		for (int y = lo(y1, y2); y <= hi(y1, y2); y++)
			for (int dz = -r; dz <= r; dz++)
				for (int dx = -r; dx <= r; dx++) {
					if (!inSphere(dx, 0, dz, r)) continue;
					if (hollow && r >= 1 && inSphere(dx, 0, dz, r - 1)) continue;
					c.set(cx + dx, y, cz + dz, b);
				}
	}

	private static boolean archOpen(int i, int j, int width, int straight) {
		if (i < 0 || i >= width || j < 0) return false;
		if (j < straight) return true;
		double cx = (width - 1) / 2.0, cy = straight - 0.5, r = width / 2.0;
		return Math.hypot(i - cx, j - cy) <= r;
	}

	public static void arch(BuildContext c, int x, int y, int z, Facing.Axis axis, int width, int height, BlockSource trim, boolean carve) {
		if (axis == Facing.Axis.Y) throw new BlueprintException("Blueprint " + c.blueprintId() + ": arch axis must be X or Z");
		int straight = height - (width + 1) / 2;
		if (width < 1 || straight < 0) throw new BlueprintException("Blueprint " + c.blueprintId() + ": arch of width " + width + " needs height >= " + ((width + 1) / 2));
		for (int j = 0; j <= height; j++) {
			for (int i = -1; i <= width; i++) {
				int px = axis == Facing.Axis.X ? x + i : x, pz = axis == Facing.Axis.X ? z : z + i;
				if (archOpen(i, j, width, straight)) {
					if (carve) c.air(px, y + j, pz);
				} else if (archOpen(i - 1, j, width, straight) || archOpen(i + 1, j, width, straight)
						|| archOpen(i, j - 1, width, straight) || archOpen(i, j + 1, width, straight)) {
					c.set(px, y + j, pz, trim);
				}
			}
		}
	}

	public static void roof(BuildContext c, RoofStyle style, int x1, int y, int z1, int x2, int z2,
							BlockSource stairs, BlockSource block, BlockSource gableEnd) {
		int ax = lo(x1, x2), bx = hi(x1, x2), az = lo(z1, z2), bz = hi(z1, z2);
		switch (style) {
			case FLAT -> fill(c, ax, y, az, bx, y, bz, block);
			case GABLED -> gabled(c, ax, y, az, bx, bz, stairs, block, gableEnd);
			case HIPPED -> hipped(c, ax, y, az, bx, bz, stairs, block);
		}
	}

	private static void gabled(BuildContext c, int ax, int y, int az, int bx, int bz, BlockSource stairs, BlockSource block, BlockSource gableEnd) {
		boolean ridgeAlongX = (bx - ax) >= (bz - az);
		int lo = ridgeAlongX ? az : ax, hi = ridgeAlongX ? bz : bx;
		int e1 = ridgeAlongX ? ax : az, e2 = ridgeAlongX ? bx : bz;
		Facing towardsHigh = ridgeAlongX ? Facing.SOUTH : Facing.EAST;
		for (int k = 0; lo + k <= hi - k; k++) {
			int a = lo + k, b = hi - k;
			for (int e = e1; e <= e2; e++) {
				if (a == b) {
					put(c, ridgeAlongX, e, y + k, a, block);
				} else {
					putStairs(c, ridgeAlongX, e, y + k, a, towardsHigh, stairs);
					putStairs(c, ridgeAlongX, e, y + k, b, towardsHigh.opposite(), stairs);
				}
			}
			if (gableEnd != null && b - a >= 2) {
				for (int m = a + 1; m <= b - 1; m++) {
					put(c, ridgeAlongX, e1, y + k, m, gableEnd);
					put(c, ridgeAlongX, e2, y + k, m, gableEnd);
				}
			}
		}
	}

	private static void put(BuildContext c, boolean ridgeAlongX, int along, int y, int across, BlockSource b) {
		if (ridgeAlongX) c.set(along, y, across, b); else c.set(across, y, along, b);
	}

	private static void putStairs(BuildContext c, boolean ridgeAlongX, int along, int y, int across, Facing f, BlockSource b) {
		if (ridgeAlongX) stairs(c, along, y, across, f, b, false); else stairs(c, across, y, along, f, b, false);
	}

	private static void hipped(BuildContext c, int ax, int y, int az, int bx, int bz, BlockSource stairs, BlockSource block) {
		for (int k = 0; ax + k <= bx - k && az + k <= bz - k; k++) {
			int x1 = ax + k, x2 = bx - k, z1 = az + k, z2 = bz - k;
			if (x1 == x2 || z1 == z2) {
				fill(c, x1, y + k, z1, x2, y + k, z2, block);
				break;
			}
			for (int z = z1; z <= z2; z++) {
				for (int x = x1; x <= x2; x++) {
					boolean n = z == z1, s = z == z2, w = x == x1, e = x == x2;
					if (!(n || s || w || e)) continue;
					Facing fz = n ? Facing.SOUTH : s ? Facing.NORTH : null;
					Facing fx = w ? Facing.EAST : e ? Facing.WEST : null;
					if (fz != null && fx != null) {
						String shape = fx == fz.clockwise() ? "outer_right" : "outer_left";
						c.setWith(x, y + k, z, stairs, "facing", fz.getName(), "half", "bottom", "shape", shape);
					} else {
						Facing f = fz != null ? fz : fx;
						stairs(c, x, y + k, z, f, stairs, false);
					}
				}
			}
		}
	}

	public static void shedRoof(BuildContext c, int x1, int y, int z1, int x2, int z2, Facing high, BlockSource stairs) {
		requireHorizontal(c, high, "shedRoof");
		int ax = lo(x1, x2), bx = hi(x1, x2), az = lo(z1, z2), bz = hi(z1, z2);
		for (int z = az; z <= bz; z++) {
			for (int x = ax; x <= bx; x++) {
				int step = switch (high) {
					case NORTH -> bz - z;
					case SOUTH -> z - az;
					case WEST -> bx - x;
					default -> x - ax;
				};
				stairs(c, x, y + step, z, high, stairs, false);
			}
		}
	}

	public static void chest(BuildContext c, int x, int y, int z, Facing facing, LootRef loot) {
		requireHorizontal(c, facing, "chest");
		c.set(x, y, z, BlockDef.of("minecraft:chest", "facing", facing.getName()));
		c.blockEntity(x, y, z, new BlockEntityData.Loot(loot.id(), null));
	}

	public static void barrel(BuildContext c, int x, int y, int z, Facing facing, LootRef loot) {
		c.set(x, y, z, BlockDef.of("minecraft:barrel", "facing", facing.getName()));
		c.blockEntity(x, y, z, new BlockEntityData.Loot(loot.id(), null));
	}

	public static void spawner(BuildContext c, int x, int y, int z, String entityId) {
		c.set(x, y, z, BlockDef.of("minecraft:spawner"));
		c.blockEntity(x, y, z, new BlockEntityData.Spawner(entityId));
	}

	public static void mob(BuildContext c, String typeId, int x, int y, int z, float yaw, boolean persistent) {
		c.entity(new EntitySpec(typeId, x + 0.5, y, z + 0.5, yaw, persistent));
	}

	public static void layer(BuildContext c, int y, Map<Character, ? extends BlockSource> legend, String... rows) {
		for (int z = 0; z < rows.length; z++) {
			String row = rows[z];
			for (int x = 0; x < row.length(); x++) {
				char ch = row.charAt(x);
				BlockSource src = legend.get(ch);
				if (src == null) {
					if (ch == ' ') continue;
					if (ch == '.') src = BlockDef.AIR;
					else throw new BlueprintException("Blueprint " + c.blueprintId() + ": layer y=" + y + " row " + z + " col " + x
							+ ": character '" + ch + "' is not in the legend");
				}
				c.set(x, y, z, src);
			}
		}
	}

	private static void requireHorizontal(BuildContext c, Facing f, String what) {
		if (!f.horizontal()) throw new BlueprintException("Blueprint " + c.blueprintId() + ": " + what + " needs a horizontal facing, got " + f);
	}
}
