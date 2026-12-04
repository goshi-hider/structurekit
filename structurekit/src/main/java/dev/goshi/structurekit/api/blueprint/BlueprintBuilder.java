package dev.goshi.structurekit.api.blueprint;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class BlueprintBuilder {
	private final Identifier id;
	private final int sx, sy, sz;
	private Palette palette = Palettes.STONE;
	private final List<Consumer<BuildContext>> steps = new ArrayList<>();
	private final List<Connector> connectors = new ArrayList<>();
	private Role foundation;
	private int foundationDepth;
	private int clearExtra = -1;
	private int bury;
	private LiquidMode liquid = LiquidMode.OVERWRITE;
	private final Set<String> tags = new java.util.TreeSet<>();
	private final Set<Identifier> allowedPalettes = new java.util.LinkedHashSet<>();

	BlueprintBuilder(Identifier id, int sx, int sy, int sz) {
		if (id == null) throw new BlueprintException("Blueprint id must not be null");
		if (sx < 1 || sy < 1 || sz < 1 || sx > Blueprint.MAX_SIZE || sy > Blueprint.MAX_SIZE || sz > Blueprint.MAX_SIZE)
			throw new BlueprintException("Blueprint " + id + ": size " + sx + "x" + sy + "x" + sz + " is invalid (each axis must be 1.." + Blueprint.MAX_SIZE + ")");
		if ((long) sx * sy * sz > Blueprint.MAX_VOLUME)
			throw new BlueprintException("Blueprint " + id + ": volume " + ((long) sx * sy * sz) + " exceeds the maximum of " + Blueprint.MAX_VOLUME + " cells");
		this.id = id;
		this.sx = sx;
		this.sy = sy;
		this.sz = sz;
	}

	private BlueprintBuilder step(Consumer<BuildContext> s) {
		steps.add(s);
		return this;
	}

	public BlueprintBuilder palette(Palette palette) { this.palette = palette; return this; }

	public BlueprintBuilder foundation(Role role, int maxDepth) { this.foundation = role; this.foundationDepth = maxDepth; return this; }

	public BlueprintBuilder clearAbove(int extraHeight) { this.clearExtra = extraHeight; return this; }

	public BlueprintBuilder bury(int depth) { this.bury = depth; return this; }

	public BlueprintBuilder liquid(LiquidMode mode) { this.liquid = mode; return this; }

	public BlueprintBuilder tags(String... tags) {
		for (String t : tags) {
			if (t == null || !t.matches("[a-z0-9_.:/-]+")) throw new BlueprintException("Blueprint " + id + ": invalid tag '" + t + "' (allowed: a-z 0-9 _ . : / -)");
			this.tags.add(t);
		}
		return this;
	}

	public BlueprintBuilder allowPalettes(Palette... palettes) {
		for (Palette p : palettes) allowedPalettes.add(p.id());
		return this;
	}

	public BlueprintBuilder connector(String name, ConnectorType type, int x, int y, int z, Facing facing) {
		return connector(name, type, x, y, z, facing, 1, 1);
	}

	public BlueprintBuilder connector(String name, ConnectorType type, int x, int y, int z, Facing facing, int width, int height) {
		for (Connector c : connectors) {
			if (c.name().equals(name)) throw new BlueprintException("Blueprint " + id + ": duplicate connector '" + name + "'");
		}
		connectors.add(new Connector(name, type, x, y, z, facing, width, height));
		return this;
	}

	public BlueprintBuilder custom(Consumer<BuildContext> body) { return step(body); }

	public BlueprintBuilder feature(Feature feature, int x, int y, int z, Facing facing) {
		if (feature == null) throw new BlueprintException("Blueprint " + id + ": feature must not be null");
		return step(c -> feature.build(c, x, y, z, facing));
	}

	public BlueprintBuilder feature(net.minecraft.resources.Identifier featureId, int x, int y, int z, Facing facing) {
		if (featureId == null) throw new BlueprintException("Blueprint " + id + ": feature id must not be null");
		return step(c -> Features.find(featureId)
				.orElseThrow(() -> new BlueprintException("Blueprint " + c.blueprintId() + ": feature " + featureId + " is not registered"))
				.build(c, x, y, z, facing));
	}

	public BlueprintBuilder repeat(int count, int dx, int dy, int dz, Consumer<BuildContext> body) {
		return step(c -> {
			for (int i = 0; i < count; i++) c.withOffset(dx * i, dy * i, dz * i, () -> body.accept(c));
		});
	}

	public <T> BlueprintBuilder each(Iterable<T> items, BiConsumer<BuildContext, T> body) {
		List<T> copy = new ArrayList<>();
		items.forEach(copy::add);
		return step(c -> { for (T t : copy) body.accept(c, t); });
	}

	public BlueprintBuilder layer(int y, Map<Character, ? extends BlockSource> legend, String... rows) {
		Map<Character, BlockSource> copy = Map.copyOf(legend);
		String[] r = rows.clone();
		return step(c -> Shapes.layer(c, y, copy, r));
	}

	public BlueprintBuilder set(int x, int y, int z, BlockSource b) { return step(c -> c.set(x, y, z, b)); }
	public BlueprintBuilder fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) { return step(c -> Shapes.fill(c, x1, y1, z1, x2, y2, z2, b)); }
	public BlueprintBuilder clear(int x1, int y1, int z1, int x2, int y2, int z2) { return step(c -> Shapes.clear(c, x1, y1, z1, x2, y2, z2)); }
	public BlueprintBuilder shell(int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) { return step(c -> Shapes.shell(c, x1, y1, z1, x2, y2, z2, b)); }
	public BlueprintBuilder hollowBox(int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) { return step(c -> Shapes.hollowBox(c, x1, y1, z1, x2, y2, z2, b)); }
	public BlueprintBuilder walls(int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) { return step(c -> Shapes.walls(c, x1, y1, z1, x2, y2, z2, b)); }
	public BlueprintBuilder floor(int y, int x1, int z1, int x2, int z2, BlockSource b) { return step(c -> Shapes.layerFlat(c, y, x1, z1, x2, z2, b)); }
	public BlueprintBuilder ceiling(int y, int x1, int z1, int x2, int z2, BlockSource b) { return step(c -> Shapes.layerFlat(c, y, x1, z1, x2, z2, b)); }
	public BlueprintBuilder pillar(int x, int y1, int y2, int z, BlockSource b) { return step(c -> Shapes.pillar(c, x, y1, y2, z, b)); }
	public BlueprintBuilder beam(int x1, int y, int z1, int x2, int z2, BlockSource b) { return step(c -> Shapes.beam(c, x1, y, z1, x2, z2, b)); }
	public BlueprintBuilder line(int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) { return step(c -> Shapes.line(c, x1, y1, z1, x2, y2, z2, b)); }
	public BlueprintBuilder stairs(int x, int y, int z, Facing facing, BlockSource b) { return step(c -> Shapes.stairs(c, x, y, z, facing, b, false)); }
	public BlueprintBuilder stairsUpsideDown(int x, int y, int z, Facing facing, BlockSource b) { return step(c -> Shapes.stairs(c, x, y, z, facing, b, true)); }
	public BlueprintBuilder stairRun(int x, int y, int z, Facing direction, int length, BlockSource b) { return step(c -> Shapes.stairRun(c, x, y, z, direction, length, b)); }
	public BlueprintBuilder slab(int x, int y, int z, SlabType type, BlockSource b) { return step(c -> Shapes.slab(c, x, y, z, type, b)); }
	public BlueprintBuilder door(int x, int y, int z, Facing facing) { return door(x, y, z, facing, false, false, Role.DOOR); }
	public BlueprintBuilder door(int x, int y, int z, Facing facing, boolean rightHinge, boolean open, BlockSource b) { return step(c -> Shapes.door(c, x, y, z, facing, rightHinge, open, b)); }
	public BlueprintBuilder window(int x1, int y1, int z1, int x2, int y2, int z2) { return window(x1, y1, z1, x2, y2, z2, Role.GLASS_PANE); }
	public BlueprintBuilder window(int x1, int y1, int z1, int x2, int y2, int z2, BlockSource b) { return step(c -> Shapes.window(c, x1, y1, z1, x2, y2, z2, b)); }
	public BlueprintBuilder windowRow(int x, int y, int z, Facing along, int count, int gap, int width, int height, BlockSource b) { return step(c -> Shapes.windowRow(c, x, y, z, along, count, gap, width, height, b)); }
	public BlueprintBuilder fence(int x1, int y1, int z1, int x2, int y2, int z2) { return step(c -> Shapes.fill(c, x1, y1, z1, x2, y2, z2, Role.FENCE)); }
	public BlueprintBuilder lowWall(int x1, int y1, int z1, int x2, int y2, int z2) { return step(c -> Shapes.fill(c, x1, y1, z1, x2, y2, z2, Role.LOW_WALL)); }
	public BlueprintBuilder ladder(int x, int y1, int y2, int z, Facing facing) { return step(c -> Shapes.ladder(c, x, y1, y2, z, facing)); }
	public BlueprintBuilder torch(int x, int y, int z) { return step(c -> Shapes.torch(c, x, y, z)); }
	public BlueprintBuilder wallTorch(int x, int y, int z, Facing facing) { return step(c -> Shapes.wallTorch(c, x, y, z, facing)); }
	public BlueprintBuilder lantern(int x, int y, int z, boolean hanging) { return step(c -> Shapes.lantern(c, x, y, z, hanging)); }
	public BlueprintBuilder bed(int x, int y, int z, Facing facing, String color) { return step(c -> Shapes.bed(c, x, y, z, facing, color)); }
	public BlueprintBuilder sign(int x, int y, int z, int rotation, String... lines) { return step(c -> Shapes.sign(c, x, y, z, rotation, lines)); }
	public BlueprintBuilder wallSign(int x, int y, int z, Facing facing, String... lines) { return step(c -> Shapes.wallSign(c, x, y, z, facing, lines)); }
	public BlueprintBuilder banner(int x, int y, int z, int rotation, String color) { return step(c -> Shapes.banner(c, x, y, z, rotation, color)); }
	public BlueprintBuilder wallBanner(int x, int y, int z, Facing facing, String color) { return step(c -> Shapes.wallBanner(c, x, y, z, facing, color)); }
	public BlueprintBuilder sphere(int cx, int cy, int cz, int r, BlockSource b, boolean hollow) { return step(c -> Shapes.sphere(c, cx, cy, cz, r, b, hollow)); }
	public BlueprintBuilder dome(int cx, int cy, int cz, int r, BlockSource b, boolean hollow) { return step(c -> Shapes.dome(c, cx, cy, cz, r, b, hollow)); }
	public BlueprintBuilder cylinder(int cx, int y1, int y2, int cz, int r, BlockSource b, boolean hollow) { return step(c -> Shapes.cylinder(c, cx, y1, y2, cz, r, b, hollow)); }
	public BlueprintBuilder arch(int x, int y, int z, Facing.Axis axis, int width, int height, BlockSource trim, boolean carve) { return step(c -> Shapes.arch(c, x, y, z, axis, width, height, trim, carve)); }
	public BlueprintBuilder roof(RoofStyle style, int x1, int y, int z1, int x2, int z2) { return roof(style, x1, y, z1, x2, z2, null); }
	public BlueprintBuilder roof(RoofStyle style, int x1, int y, int z1, int x2, int z2, BlockSource gableEnd) { return step(c -> Shapes.roof(c, style, x1, y, z1, x2, z2, Role.ROOF_STAIR, Role.ROOF, gableEnd)); }
	public BlueprintBuilder shedRoof(int x1, int y, int z1, int x2, int z2, Facing high) { return step(c -> Shapes.shedRoof(c, x1, y, z1, x2, z2, high, Role.ROOF_STAIR)); }
	public BlueprintBuilder chest(int x, int y, int z, Facing facing, LootRef loot) { return step(c -> Shapes.chest(c, x, y, z, facing, loot)); }
	public BlueprintBuilder barrel(int x, int y, int z, Facing facing, LootRef loot) { return step(c -> Shapes.barrel(c, x, y, z, facing, loot)); }
	public BlueprintBuilder spawner(int x, int y, int z, String entityId) { return step(c -> Shapes.spawner(c, x, y, z, entityId)); }
	public BlueprintBuilder mob(String typeId, int x, int y, int z, float yaw, boolean persistent) { return step(c -> Shapes.mob(c, typeId, x, y, z, yaw, persistent)); }

	private Set<Identifier> withDefault() {
		Set<Identifier> all = new java.util.LinkedHashSet<>(allowedPalettes);
		all.add(palette.id());
		return all;
	}

	public Blueprint build() {
		Set<String> names = new HashSet<>();
		for (Connector c : connectors) {
			if (!names.add(c.name())) throw new BlueprintException("Blueprint " + id + ": duplicate connector '" + c.name() + "'");
			if (c.x() < 0 || c.y() < 0 || c.z() < 0 || c.x() >= sx || c.y() >= sy || c.z() >= sz)
				throw new BlueprintException("Blueprint " + id + ": connector '" + c.name() + "' is outside the blueprint");
			boolean alongX = c.facing().axis() == Facing.Axis.Z;
			int ex = c.x() + (alongX ? c.width() - 1 : 0), ez = c.z() + (alongX ? 0 : c.width() - 1);
			if (ex >= sx || ez >= sz || c.y() + c.height() > sy)
				throw new BlueprintException("Blueprint " + id + ": connector '" + c.name() + "' opening does not fit inside the blueprint");
		}
		TerrainOptions terrain;
		try {
			terrain = new TerrainOptions(foundation, foundationDepth, clearExtra, bury, liquid);
		} catch (BlueprintException e) {
			throw new BlueprintException("Blueprint " + id + ": " + e.getMessage(), e);
		}
		Blueprint bp = new Blueprint(id, sx, sy, sz, palette, List.copyOf(steps), terrain, List.copyOf(connectors),
				java.util.Collections.unmodifiableSet(new java.util.TreeSet<>(tags)),
				java.util.Collections.unmodifiableSet(allowedPalettes.isEmpty() ? new java.util.LinkedHashSet<Identifier>() : withDefault()));
		bp.bake(0L);
		return bp;
	}
}
