package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.internal.event.PieceEvents;
import dev.goshi.structurekit.internal.SkStats;
import dev.goshi.structurekit.api.event.PieceSource;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.goshi.structurekit.api.blueprint.AsciiPreview;
import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.api.blueprint.BlueprintPlacer;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.SkLog;
import dev.goshi.structurekit.internal.piece.PieceData;
import dev.goshi.structurekit.internal.piece.PieceResolver;
import net.minecraft.nbt.CompoundTag;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class SkCommands {
	private static final SuggestionProvider<CommandSourceStack> BLUEPRINTS = (ctx, builder) -> {
		String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
		for (String id : BlueprintRegistry.ids()) if (id.toLowerCase(Locale.ROOT).startsWith(typed)) builder.suggest(id);
		return builder.buildFuture();
	};
	private static final SuggestionProvider<CommandSourceStack> ROTATIONS = (ctx, builder) -> {
		for (String s : new String[]{"none", "cw90", "cw180", "ccw90"}) builder.suggest(s);
		return builder.buildFuture();
	};
	private static final SuggestionProvider<CommandSourceStack> MIRRORS = (ctx, builder) -> {
		for (String s : new String[]{"none", "left_right", "front_back"}) builder.suggest(s);
		return builder.buildFuture();
	};

	private static final SuggestionProvider<CommandSourceStack> TAGS = (ctx, builder) -> {
		String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
		for (String t : BlueprintRegistry.global().allTags()) if (t.startsWith(typed)) builder.suggest(t);
		return builder.buildFuture();
	};

	private static final SuggestionProvider<CommandSourceStack> STRUCTURES = (ctx, builder) -> {
		String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
		for (var d : dev.goshi.structurekit.internal.structure.StructureRegistry.global().all()) {
			if (d.id().toString().startsWith(typed)) builder.suggest(d.id().toString());
		}
		return builder.buildFuture();
	};

	private static final SuggestionProvider<CommandSourceStack> THEMES = (ctx, builder) -> {
		String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
		for (String id : dev.goshi.structurekit.internal.room.ThemeRegistry.global().ids()) if (id.startsWith(typed)) builder.suggest(id);
		return builder.buildFuture();
	};

	private SkCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(root()));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> root() {
		return Commands.literal("structurekit")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("place")
						.then(Commands.literal("structure")
								.then(Commands.argument("structure", IdentifierArgument.id()).suggests(STRUCTURES)
										.executes(c -> StructureCommands.placeStructure(c, null, Rot.NONE))
										.then(Commands.argument("seed", LongArgumentType.longArg())
												.executes(c -> StructureCommands.placeStructure(c, LongArgumentType.getLong(c, "seed"), Rot.NONE))
												.then(Commands.argument("rotation", StringArgumentType.word()).suggests(ROTATIONS)
														.executes(c -> StructureCommands.placeStructure(c, LongArgumentType.getLong(c, "seed"),
																rot(StringArgumentType.getString(c, "rotation"))))))))
						.then(Commands.literal("theme")
								.then(Commands.argument("theme", IdentifierArgument.id()).suggests(THEMES)
										.executes(c -> StructureCommands.placeTheme(c, null, Rot.NONE))
										.then(Commands.argument("seed", LongArgumentType.longArg())
												.executes(c -> StructureCommands.placeTheme(c, LongArgumentType.getLong(c, "seed"), Rot.NONE))
												.then(Commands.argument("rotation", StringArgumentType.word()).suggests(ROTATIONS)
														.executes(c -> StructureCommands.placeTheme(c, LongArgumentType.getLong(c, "seed"),
																rot(StringArgumentType.getString(c, "rotation"))))))))
						.then(Commands.argument("blueprint", IdentifierArgument.id()).suggests(BLUEPRINTS)
								.executes(c -> place(c, "none", null, "none"))
								.then(Commands.argument("rotation", StringArgumentType.word()).suggests(ROTATIONS)
										.executes(c -> place(c, StringArgumentType.getString(c, "rotation"), null, "none"))
										.then(Commands.argument("seed", LongArgumentType.longArg())
												.executes(c -> place(c, StringArgumentType.getString(c, "rotation"), LongArgumentType.getLong(c, "seed"), "none"))
												.then(Commands.argument("mirror", StringArgumentType.word()).suggests(MIRRORS)
														.executes(c -> place(c, StringArgumentType.getString(c, "rotation"),
																LongArgumentType.getLong(c, "seed"), StringArgumentType.getString(c, "mirror"))))))))
				.then(Commands.literal("preview")
						.then(Commands.argument("blueprint", IdentifierArgument.id()).suggests(BLUEPRINTS)
								.executes(c -> preview(c, 0L))
								.then(Commands.argument("seed", LongArgumentType.longArg())
										.executes(c -> preview(c, LongArgumentType.getLong(c, "seed"))))))
				.then(Commands.literal("info")
						.then(Commands.argument("blueprint", IdentifierArgument.id()).suggests(BLUEPRINTS).executes(SkCommands::info)))
				.then(Commands.literal("piecetest")
						.then(Commands.argument("blueprint", IdentifierArgument.id()).suggests(BLUEPRINTS)
								.executes(c -> pieceTest(c, "none", null, "none"))
								.then(Commands.argument("rotation", StringArgumentType.word()).suggests(ROTATIONS)
										.executes(c -> pieceTest(c, StringArgumentType.getString(c, "rotation"), null, "none"))
										.then(Commands.argument("seed", LongArgumentType.longArg())
												.executes(c -> pieceTest(c, StringArgumentType.getString(c, "rotation"), LongArgumentType.getLong(c, "seed"), "none"))
												.then(Commands.argument("mirror", StringArgumentType.word()).suggests(MIRRORS)
														.executes(c -> pieceTest(c, StringArgumentType.getString(c, "rotation"),
																LongArgumentType.getLong(c, "seed"), StringArgumentType.getString(c, "mirror"))))))))
				.then(Commands.literal("list")
						.then(Commands.literal("blueprints").executes(c -> listBlueprints(c, null))
								.then(Commands.argument("tag", StringArgumentType.greedyString()).suggests(TAGS)
										.executes(c -> listBlueprints(c, StringArgumentType.getString(c, "tag")))))
						.then(Commands.literal("tags").executes(SkCommands::listTags))
						.then(Commands.literal("injections").executes(SkCommands::listInjections))
						.then(Commands.literal("structures").executes(StructureCommands::listStructures))
						.then(Commands.literal("themes").executes(StructureCommands::listThemes))
						.then(Commands.literal("attachments").executes(StructureCommands::listAttachments))
						.then(Commands.literal("processors").executes(StructureCommands::listProcessors)))
				.then(Commands.literal("graph").executes(StructureCommands::graph))
				.then(Commands.literal("export")
						.then(Commands.argument("blueprint", IdentifierArgument.id()).suggests(BLUEPRINTS)
								.executes(c -> ExportCommand.export(c, IdentifierArgument.getId(c, "blueprint"), 0L))
								.then(Commands.argument("seed", LongArgumentType.longArg())
										.executes(c -> ExportCommand.export(c, IdentifierArgument.getId(c, "blueprint"), LongArgumentType.getLong(c, "seed"))))))
				.then(Commands.literal("stats").executes(c -> StructureCommands.stats(c, false))
						.then(Commands.literal("reset").executes(c -> StructureCommands.stats(c, true))))
				.then(Commands.literal("dump")
						.then(Commands.literal("pieces").executes(StructureCommands::dumpPieces))
						.then(Commands.literal("pools").executes(c -> dumpPools(c, ""))
								.then(Commands.argument("filter", StringArgumentType.greedyString())
										.executes(c -> dumpPools(c, StringArgumentType.getString(c, "filter"))))));
	}

	private static CommandSyntaxException fail(String message) {
		return new SimpleCommandExceptionType(Component.literal(message)).create();
	}

	private static String modName(String id) {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(id).map(m -> m.getMetadata().getName() + " (" + id + ")").orElse(id + " (no such mod)");
	}

	private static Blueprint blueprint(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		Identifier id = IdentifierArgument.getId(c, "blueprint");
		return BlueprintRegistry.get(id).orElseThrow(() -> fail("No blueprint registered as " + id + ". Try /structurekit list blueprints"));
	}

	static Rot rot(String s) throws CommandSyntaxException {
		return switch (s.toLowerCase(Locale.ROOT)) {
			case "none", "0" -> Rot.NONE;
			case "cw90", "90" -> Rot.CW_90;
			case "cw180", "180" -> Rot.CW_180;
			case "ccw90", "270" -> Rot.CCW_90;
			default -> throw fail("Unknown rotation '" + s + "' (none, cw90, cw180, ccw90)");
		};
	}

	private static Mirror mirror(String s) throws CommandSyntaxException {
		return switch (s.toLowerCase(Locale.ROOT)) {
			case "none" -> Mirror.NONE;
			case "left_right" -> Mirror.LEFT_RIGHT;
			case "front_back" -> Mirror.FRONT_BACK;
			default -> throw fail("Unknown mirror '" + s + "' (none, left_right, front_back)");
		};
	}

	private static int place(CommandContext<CommandSourceStack> c, String rotation, Long seedArg, String mirror) throws CommandSyntaxException {
		CommandSourceStack src = c.getSource();
		Blueprint bp = blueprint(c);
		Rot rot = rot(rotation);
		Mirror mir = mirror(mirror);
		ServerLevel level = src.getLevel();
		long seed = seedArg != null ? seedArg : level.getRandom().nextLong();
		BlockPos at = src.getPlayerOrException().blockPosition();
		int oy = at.getY() - bp.terrain().buryDepth();
		try {
			BakedBlueprint baked = bp.bake(seed, null, rot, mir);
			McBlockWorld world = new McBlockWorld(level);
			long t0 = System.nanoTime();
			BlueprintPlacer.place(world, baked, at.getX(), oy, at.getZ(), Box.unbounded());
			SkStats.write(System.nanoTime() - t0);
			PieceEvents.placed(bp.id(), PieceSource.COMMAND, null, null, null, at.getX(), oy, at.getZ(), rot, mir, seed,
					BlueprintPlacer.affectedBox(baked, at.getX(), oy, at.getZ()), Box.unbounded(), world, level);
			src.sendSuccess(() -> Component.literal("Placed " + bp.id() + " (" + baked.sizeX() + "x" + baked.sizeY() + "x" + baked.sizeZ()
					+ ") at " + at.getX() + " " + oy + " " + at.getZ() + "; min corner = your position; rot=" + rot + " mirror=" + mir + " seed=" + seed), true);
			return 1;
		} catch (BlueprintException e) {
			SkLog.error("Failed to place " + bp.id(), e);
			throw fail(e.getMessage());
		}
	}

	private static int preview(CommandContext<CommandSourceStack> c, long seed) throws CommandSyntaxException {
		CommandSourceStack src = c.getSource();
		Blueprint bp = blueprint(c);
		List<String> lines;
		try {
			lines = AsciiPreview.render(bp.bake(seed));
		} catch (BlueprintException e) {
			throw fail(e.getMessage());
		}
		SkLog.info("Preview of {}:\n{}", bp.id(), String.join("\n", lines));
		List<String> chunks = new ArrayList<>();
		StringBuilder cur = new StringBuilder();
		for (String line : lines) {
			boolean header = line.startsWith("Layer y=") || line.equals("Legend:") || line.equals("Connectors:");
			if (header && cur.length() > 0) {
				chunks.add(cur.toString());
				cur.setLength(0);
			}
			if (cur.length() > 0) cur.append('\n');
			cur.append(line);
		}
		if (cur.length() > 0) chunks.add(cur.toString());
		for (String chunk : chunks) src.sendSuccess(() -> Component.literal(chunk), false);
		return lines.size();
	}

	private static int listBlueprints(CommandContext<CommandSourceStack> c, String tag) {
		List<String> ids = tag == null ? BlueprintRegistry.ids()
				: BlueprintRegistry.global().withTag(tag).stream().map(b -> b.id().toString()).toList();
		String what = tag == null ? "Blueprints" : "Blueprints tagged '" + tag + "'";
		c.getSource().sendSuccess(() -> Component.literal(ids.isEmpty() ? "No blueprints found." : what + " (" + ids.size() + "): " + String.join(", ", ids)), false);
		return ids.size();
	}

	private static int listTags(CommandContext<CommandSourceStack> c) {
		List<String> tags = BlueprintRegistry.global().allTags();
		c.getSource().sendSuccess(() -> Component.literal(tags.isEmpty() ? "No tags in use." : "Tags (" + tags.size() + "): " + String.join(", ", tags)), false);
		return tags.size();
	}

	private static int info(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		Blueprint bp = blueprint(c);
		StringBuilder sb = new StringBuilder();
		sb.append(bp.id()).append(": ").append(bp.sizeX()).append('x').append(bp.sizeY()).append('x').append(bp.sizeZ());
		sb.append("\n  tags: ").append(bp.tags().isEmpty() ? "(none)" : String.join(", ", bp.tags()));
		sb.append("\n  default palette: ").append(bp.defaultPalette().id());
		sb.append("\n  allowed palettes: ").append(bp.allowedPalettes().isEmpty() ? "any" : bp.allowedPalettes().stream().map(Identifier::toString).collect(java.util.stream.Collectors.joining(", ")));
		sb.append("\n  terrain: ").append(bp.terrain());
		sb.append("\n  connectors: ").append(bp.connectors().isEmpty() ? "(none)" : "");
		for (var k : bp.connectors()) {
			sb.append("\n    ").append(k.name()).append(" [").append(k.type().id()).append("] at ").append(k.x()).append(',').append(k.y()).append(',').append(k.z())
					.append(" facing ").append(k.facing().getName()).append(" size ").append(k.width()).append('x').append(k.height());
		}
		String text = sb.toString();
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return 1;
	}

	private static int pieceTest(CommandContext<CommandSourceStack> c, String rotation, Long seedArg, String mirror) throws CommandSyntaxException {
		CommandSourceStack src = c.getSource();
		Identifier id = IdentifierArgument.getId(c, "blueprint");
		Rot rot = rot(rotation);
		Mirror mir = mirror(mirror);
		ServerLevel level = src.getLevel();
		long seed = seedArg != null ? seedArg : level.getRandom().nextLong();
		BlockPos at = src.getPlayerOrException().blockPosition();

		Blueprint bp = BlueprintRegistry.get(id).orElse(null);
		PieceData data;
		try {
			data = bp != null
					? PieceData.create(bp.bake(seed, null, rot, mir), at.getX(), at.getY() - bp.terrain().buryDepth(), at.getZ())
					: new PieceData(id, at.getX(), at.getY(), at.getZ(), rot, mir, seed, null,
							new Box(at.getX(), at.getY(), at.getZ(), at.getX() + 4, at.getY() + 4, at.getZ() + 4), 5, 5, 5);
		} catch (BlueprintException e) {
			throw fail(e.getMessage());
		}

		CompoundTag tag = new CompoundTag();
		data.write(new TagData(tag));
		List<String> readWarnings = new ArrayList<>();
		PieceData back = PieceData.read(new TagData(tag), readWarnings);
		if (!data.equals(back)) throw fail("NBT round trip changed the piece data!\n before: " + data + "\n after:  " + back);

		PieceResolver.Resolution res = PieceResolver.resolve(back, BlueprintRegistry.global());
		if (res instanceof PieceResolver.Unresolved u) {
			src.sendSuccess(() -> Component.literal("NBT round trip OK. Piece skipped safely, nothing placed: " + u.reason()), true);
			return 0;
		}
		PieceResolver.Resolved resolved = (PieceResolver.Resolved) res;
		Box b = back.bounds();
		List<int[]> chunks = new ArrayList<>();
		for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
			for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) chunks.add(new int[]{cx, cz});
		Collections.shuffle(chunks, new java.util.Random(seed));
		McBlockWorld world = new McBlockWorld(level);
		int minY = level.getMinY(), maxY = level.getMinY() + level.getHeight() - 1;
		for (int[] ch : chunks) {
			Box chunkBox = Box.ofChunk(ch[0], ch[1], minY, maxY);
			PieceResolver.place(world, back, resolved, chunkBox);
			PieceEvents.placed(back, PieceSource.COMMAND, null, null, chunkBox, world, level);
		}
		int n = chunks.size();
		src.sendSuccess(() -> Component.literal("Piece pipeline OK: NBT round trip identical, placed " + id + " in " + n
				+ " chunk pass(es) (shuffled) with bounds " + b.minX() + "," + b.minY() + "," + b.minZ() + " -> " + b.maxX() + "," + b.maxY() + "," + b.maxZ()
				+ (resolved.warnings().isEmpty() ? "" : "; warnings: " + resolved.warnings())), true);
		return n;
	}

	private static int listInjections(CommandContext<CommandSourceStack> c) {
		List<dev.goshi.structurekit.api.inject.Injection> all = dev.goshi.structurekit.api.StructureKit.injections();
		StringBuilder sb = new StringBuilder(all.isEmpty() ? "No injections registered." : "Injections (" + all.size() + ", in application order):");
		for (var inj : all) {
			sb.append("\n").append(inj.id()).append(" priority ").append(inj.priority());
			for (String line : inj.describe()) sb.append("\n  ").append(line);
		}
		String text = sb.toString();
		SkLog.info("{}", text);
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return all.size();
	}

	private static int dumpPools(CommandContext<CommandSourceStack> c, String filter) {
		var registry = c.getSource().getServer().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.TEMPLATE_POOL);
		java.util.Map<Identifier, List<String>> report = PoolInjector.report();
		List<String> lines = new ArrayList<>();
		int pools = 0, ours = 0;
		List<Identifier> ids = new ArrayList<>(registry.keySet());
		ids.sort(java.util.Comparator.comparing(Identifier::toString));
		for (Identifier id : ids) {
			if (!id.toString().contains(filter)) continue;
			var pool = registry.getValue(id);
			if (pool == null) continue;
			pools++;
			int sk = 0;
			StringBuilder sb = new StringBuilder(id.toString()).append(" (fallback ").append(pool.getFallback().unwrapKey().map(k -> k.identifier().toString()).orElse("?")).append(")");
			for (var pair : pool.getTemplates()) {
				boolean mine = pair.getFirst() instanceof BlueprintPoolElement;
				if (mine) sk++;
				sb.append("\n  ").append(pair.getSecond()).append(" x ").append(mine ? "* " : "").append(pair.getFirst());
				if (pair.getFirst() instanceof BlueprintPoolElement e && e.source() != null) sb.append(" [mod: ").append(modName(e.source().getNamespace())).append(']');
			}
			for (String r : report.getOrDefault(id, List.of())) sb.append("\n  log: ").append(r);
			ours += sk;
			lines.add(sb.toString());
			int skf = sk, total = pool.getTemplates().size();
			if (sk > 0 || !filter.isEmpty()) {
				c.getSource().sendSuccess(() -> Component.literal(id + ": " + total + " element(s), " + skf + " from StructureKit"), false);
			}
		}
		SkLog.info("Template pools matching '{}' ({}):\n{}", filter, pools, String.join("\n", lines));
		int p = pools, o = ours;
		c.getSource().sendSuccess(() -> Component.literal(p + " pool(s) match '" + filter + "', " + o + " StructureKit element(s). Full listing (with weights) written to the log; * marks StructureKit elements."), false);
		return pools;
	}
}
