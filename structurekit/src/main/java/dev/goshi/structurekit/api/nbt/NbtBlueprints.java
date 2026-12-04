package dev.goshi.structurekit.api.nbt;

import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintBuilder;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.BuildContext;
import dev.goshi.structurekit.api.blueprint.EntitySpec;
import dev.goshi.structurekit.api.blueprint.Role;
import dev.goshi.structurekit.internal.SkLog;
import dev.goshi.structurekit.internal.mc.NbtTemplate;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class NbtBlueprints {
	public static final String FOLDER = "structurekit";

	private static final int PALETTE_SALT = 0x4E425450;

	private NbtBlueprints() {
	}

	public static BlueprintBuilder builder(Identifier id) {
		return builder(id, NbtOptions.DEFAULT);
	}

	public static BlueprintBuilder builder(Identifier id, NbtOptions options) {
		Path file = find(id).orElseThrow(() -> new BlueprintException("Blueprint " + id + ": no template file " + resourcePath(id)
				+ " in any mod. Put it in src/main/resources/" + resourcePath(id)));
		try (InputStream in = Files.newInputStream(file)) {
			return builder(id, in, options);
		} catch (IOException e) {
			throw new BlueprintException("Blueprint " + id + ": could not read " + resourcePath(id) + ": " + e.getMessage(), e);
		}
	}

	public static Blueprint load(Identifier id) {
		return builder(id).build();
	}

	public static BlueprintBuilder builder(Identifier id, InputStream in, NbtOptions options) {
		NbtTemplate t = NbtTemplate.read(in, id.toString());
		if (options.paletteIndex() >= t.palettes().size()) {
			throw new BlueprintException("Blueprint " + id + ": palette " + options.paletteIndex() + " requested but the template has "
					+ t.palettes().size());
		}
		return Blueprint.builder(id, t.sizeX(), t.sizeY(), t.sizeZ()).custom(ctx -> place(ctx, t, options));
	}

	public static List<Blueprint> registerAll(String modId) {
		return registerAll(modId, NbtOptions.DEFAULT);
	}

	public static List<Blueprint> registerAll(String modId, NbtOptions options) {
		ModContainer mod = FabricLoader.getInstance().getModContainer(modId)
				.orElseThrow(() -> new BlueprintException("registerAll: no mod with id '" + modId + "'"));
		List<Identifier> ids = new ArrayList<>();
		for (Path root : mod.getRootPaths()) {
			Path dir = root.resolve("data").resolve(modId).resolve(FOLDER);
			if (!Files.isDirectory(dir)) continue;
			try (Stream<Path> files = Files.walk(dir)) {
				files.filter(f -> Files.isRegularFile(f) && f.getFileName().toString().endsWith(".nbt")).forEach(f -> {
					StringBuilder path = new StringBuilder();
					for (Path part : dir.relativize(f)) path.append(path.isEmpty() ? "" : "/").append(part);
					String p = path.substring(0, path.length() - ".nbt".length());
					Identifier id = Identifier.tryBuild(modId, p);
					if (id == null) {
						SkLog.warn("Skipping template {}: '{}' is not a valid id path (use lower case, digits and _ - . /)", f, p);
					} else if (!ids.contains(id)) {
						ids.add(id);
					}
				});
			} catch (IOException e) {
				throw new BlueprintException("registerAll: could not list " + dir + ": " + e.getMessage(), e);
			}
		}
		ids.sort(null);
		List<Blueprint> out = new ArrayList<>(ids.size());
		for (Identifier id : ids) out.add(StructureKit.registerBlueprint(builder(id, options).tags("nbt").build()));
		SkLog.info("Registered {} .nbt blueprint(s) from {}", out.size(), modId);
		return out;
	}

	public static String resourcePath(Identifier id) {
		return "data/" + id.getNamespace() + "/" + FOLDER + "/" + id.getPath() + ".nbt";
	}

	private static Optional<Path> find(Identifier id) {
		String path = resourcePath(id);
		FabricLoader loader = FabricLoader.getInstance();
		Optional<Path> own = loader.getModContainer(id.getNamespace()).flatMap(m -> m.findPath(path));
		if (own.isPresent()) return own;
		for (ModContainer m : loader.getAllMods()) {
			Optional<Path> p = m.findPath(path);
			if (p.isPresent()) return p;
		}
		return Optional.empty();
	}

	private static void place(BuildContext ctx, NbtTemplate t, NbtOptions o) {
		int pi = o.paletteIndex() >= 0 ? o.paletteIndex()
				: t.palettes().size() == 1 ? 0 : (int) Math.floorMod(ctx.hash(0, 0, 0, PALETTE_SALT), (long) t.palettes().size());
		List<BlockDef> palette = t.palettes().get(pi);
		Map<String, Role> roles = o.roles();
		for (NbtTemplate.Block b : t.blocks()) {
			BlockDef def = b.fixed();
			if (def == null) {
				if (b.state() < 0 || b.state() >= palette.size()) {
					SkLog.warnOnce("nbtstate:" + ctx.blueprintId(), "Blueprint {}: template block at {},{},{} uses missing palette entry {}; skipping",
							ctx.blueprintId(), b.x(), b.y(), b.z(), b.state());
					continue;
				}
				def = palette.get(b.state());
			}
			if (def.id().equals("minecraft:structure_void")) continue;
			if (def.isAir() && o.ignoresAir()) continue;
			Role role = roles.get(def.id());
			if (role != null) {
				String[] props = new String[def.properties().size() * 2];
				int i = 0;
				for (Map.Entry<String, String> e : def.properties().entrySet()) {
					props[i++] = e.getKey();
					props[i++] = e.getValue();
				}
				ctx.setWith(b.x(), b.y(), b.z(), role, props);
			} else {
				ctx.set(b.x(), b.y(), b.z(), def);
			}
			if (b.nbt() != null && o.keepsBlockEntities()) ctx.blockEntity(b.x(), b.y(), b.z(), new BlockEntityData.Nbt(b.nbt()));
		}
		if (!o.keepsEntities()) return;
		for (NbtTemplate.Entity e : t.entities()) {
			if (e.x() < 0 || e.y() < 0 || e.z() < 0 || e.x() >= t.sizeX() || e.y() >= t.sizeY() || e.z() >= t.sizeZ()) {
				SkLog.warnOnce("nbtent:" + ctx.blueprintId() + e.typeId(), "Blueprint {}: entity {} at {},{},{} is outside the template; skipping it",
						ctx.blueprintId(), e.typeId(), e.x(), e.y(), e.z());
				continue;
			}
			ctx.entity(new EntitySpec(e.typeId(), e.x(), e.y(), e.z(), e.yaw(), false,
					new EntitySpec.NbtData(e.snbt(), e.blockX(), e.blockY(), e.blockZ())));
		}
	}
}
