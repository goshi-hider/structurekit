package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.internal.event.PieceEvents;
import dev.goshi.structurekit.internal.SkStats;
import dev.goshi.structurekit.api.event.PieceSource;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.api.blueprint.BlueprintPlacer;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.room.RoomLayout;
import dev.goshi.structurekit.api.room.Theme;
import dev.goshi.structurekit.api.structure.PlacedPiece;
import dev.goshi.structurekit.api.structure.StructureDefinition;
import dev.goshi.structurekit.internal.SkLog;
import dev.goshi.structurekit.api.attach.Attachment;
import dev.goshi.structurekit.api.blueprint.Features;
import dev.goshi.structurekit.internal.attach.AttachmentRegistry;
import dev.goshi.structurekit.internal.processor.ProcessorRegistry;
import dev.goshi.structurekit.internal.processor.ProcessorWorld;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import dev.goshi.structurekit.internal.room.RoomGenerator;
import dev.goshi.structurekit.internal.room.ThemeRegistry;
import dev.goshi.structurekit.internal.structure.Callbacks;
import dev.goshi.structurekit.internal.structure.LayoutPlanner;
import dev.goshi.structurekit.internal.structure.LootRewriteWorld;
import dev.goshi.structurekit.internal.structure.StructureRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

final class StructureCommands {
	private StructureCommands() {
	}

	private static CommandSyntaxException fail(String message) {
		return new SimpleCommandExceptionType(Component.literal(message)).create();
	}

	static int placeStructure(CommandContext<CommandSourceStack> c, Long seedArg, Rot turn) throws CommandSyntaxException {
		Identifier id = IdentifierArgument.getId(c, "structure");
		StructureDefinition def = StructureRegistry.global().find(id)
				.orElseThrow(() -> fail("No StructureKit structure " + id + ". Try /structurekit list structures"));
		ServerLevel level = c.getSource().getLevel();
		long seed = seedArg != null ? seedArg : level.getRandom().nextLong();
		LayoutPlanner.Plan plan;
		try {
			plan = LayoutPlanner.plan(def, seed, StructureKit.config().retryBudget());
		} catch (RuntimeException e) {
			SkLog.error("Planning " + id + " failed", e);
			throw fail("Planning failed: " + e.getMessage());
		}
		if (plan.rooms() != null) ThemeRegistry.global().recordLast(plan.rooms());
		long t0 = System.nanoTime();
		int n = place(c, LayoutPlanner.rotate(plan, turn), def, seed);
		long ms = (System.nanoTime() - t0) / 1_000_000;
		String extra = plan.rooms() != null && plan.rooms().fallback() ? " (FALLBACK layout, see /structurekit graph)" : "";
		c.getSource().sendSuccess(() -> Component.literal("Placed structure " + id + " (" + n + " piece(s), seed " + seed + ", rotation " + turn + ", "
				+ ms + " ms to write the blocks)" + extra
				+ ". Biome, height rule and conditions were ignored; use /place structure " + id + " for real generation."), true);
		return n;
	}

	static int placeTheme(CommandContext<CommandSourceStack> c, Long seedArg, Rot turn) throws CommandSyntaxException {
		Identifier id = IdentifierArgument.getId(c, "theme");
		Theme theme = ThemeRegistry.global().find(id).orElseThrow(() -> fail("No theme " + id + ". Try /structurekit list themes"));
		ServerLevel level = c.getSource().getLevel();
		long seed = seedArg != null ? seedArg : level.getRandom().nextLong();
		long t0 = System.nanoTime();
		RoomLayout layout = RoomGenerator.generate(theme, seed, StructureKit.config().retryBudget());
		long micros = (System.nanoTime() - t0) / 1000;
		ThemeRegistry.global().recordLast(layout);
		SkLog.info("{}", String.join("\n", layout.describe()));
		long t1 = System.nanoTime();
		int n = place(c, LayoutPlanner.rotate(LayoutPlanner.plan(layout, seed), turn), null, seed);
		long ms = (System.nanoTime() - t1) / 1_000_000;
		c.getSource().sendSuccess(() -> Component.literal("Placed theme " + id + ": " + layout.roomCount() + " room(s), " + (n - layout.roomCount())
				+ " cap(s), " + layout.attempts() + " attempt(s), " + micros + " us to plan, " + ms + " ms to write, seed " + seed + ", rotation " + turn
				+ (layout.fallback() ? ", FALLBACK: " + String.join("; ", layout.problems()) : "")
				+ (layout.openEnds().isEmpty() ? "" : ", " + layout.openEnds().size() + " open end(s)") + ". Graph in the log; /structurekit graph"), true);
		return n;
	}

	private static int place(CommandContext<CommandSourceStack> c, LayoutPlanner.Plan plan, StructureDefinition def, long seed) throws CommandSyntaxException {
		ServerLevel level = c.getSource().getLevel();
		BlockPos at = c.getSource().getPlayerOrException().blockPosition();
		LayoutPlanner.PlannedPiece start = plan.pieces().get(0);
		int ox = at.getX() - start.x(), oy = at.getY() - start.y() - start.blueprint().terrain().buryDepth(), oz = at.getZ() - start.z();
		McBlockWorld world = new McBlockWorld(level);
		List<PlacedPiece> placed = new ArrayList<>();
		int count = 0;
		for (int i = 0; i < plan.pieces().size(); i++) {
			LayoutPlanner.PlannedPiece p = plan.pieces().get(i);
			try {
				BakedBlueprint baked = p.blueprint().bake(p.seed(), p.palette(), p.rot(), Mirror.NONE);
				BlockWorld target = def != null && !def.lootHooks().isEmpty() ? new LootRewriteWorld(world, p.blueprint().id(), def.lootHooks()) : world;
				int x = ox + p.x(), y = oy + p.y(), z = oz + p.z();
				if (def != null) target = ProcessorWorld.wrap(target, def.processors(), p.blueprint().id(), p.seed(), x, y, z);
				long t0 = System.nanoTime();
				BlueprintPlacer.place(target, baked, x, y, z, Box.unbounded());
				SkStats.write(System.nanoTime() - t0);
				PlacedPiece pp = new PlacedPiece(p.blueprint().id(), BlueprintPlacer.affectedBox(baked, x, y, z), x, y, z, p.rot());
				placed.add(pp);
				if (def != null) Callbacks.piece(def, pp, i, SkRandomSeeds.piece(seed, i), Box.unbounded(), world, level);
				PieceEvents.placed(p.blueprint().id(), PieceSource.COMMAND, def != null ? def.id() : null, null, null, x, y, z, p.rot(), Mirror.NONE,
						p.seed(), pp.bounds(), Box.unbounded(), world, level);
				count++;
			} catch (BlueprintException e) {
				throw fail(e.getMessage());
			}
		}
		if (def != null) {
			Box b = plan.bounds();
			Callbacks.structure(def, List.copyOf(placed), new Box(ox + b.minX(), oy + b.minY(), oz + b.minZ(), ox + b.maxX(), oy + b.maxY(), oz + b.maxZ()),
					seed, Box.unbounded(), world, level);
		}
		return count;
	}

	static int listStructures(CommandContext<CommandSourceStack> c) {
		List<StructureDefinition> all = StructureRegistry.global().all();
		StringBuilder sb = new StringBuilder(all.isEmpty() ? "No StructureKit structures registered." : "Structures (" + all.size() + "):");
		for (StructureDefinition d : all) for (String line : d.describe()) sb.append('\n').append(line);
		String text = sb.toString();
		SkLog.info("{}", text);
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return all.size();
	}

	static int listThemes(CommandContext<CommandSourceStack> c) {
		List<String> ids = ThemeRegistry.global().ids();
		StringBuilder sb = new StringBuilder(ids.isEmpty() ? "No themes registered." : "Themes (" + ids.size() + "):");
		for (String s : ids) {
			Theme t = ThemeRegistry.global().find(Identifier.parse(s)).orElseThrow();
			sb.append('\n').append(s).append(": ").append(t.rooms().size()).append(" room(s), ").append(t.starts().size()).append(" start(s), ")
					.append(t.caps().size()).append(" cap(s), rooms ").append(t.minRooms()).append("..").append(t.maxRooms())
					.append(", depth ").append(t.maxDepth()).append(", branching ").append(t.maxBranching());
			for (Theme.TagRule r : t.rules()) sb.append("\n  tag ").append(r.tag()).append(": ").append(r.count());
		}
		String text = sb.toString();
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return ids.size();
	}

	static int stats(CommandContext<CommandSourceStack> c, boolean reset) {
		String text = String.join("\n", SkStats.describe());
		SkLog.info("{}", text);
		c.getSource().sendSuccess(() -> Component.literal(text + (reset ? "\nCounters reset." : "")), false);
		if (reset) SkStats.reset();
		return 1;
	}

	static int listAttachments(CommandContext<CommandSourceStack> c) {
		List<Attachment> all = AttachmentRegistry.global().all();
		StringBuilder sb = new StringBuilder(all.isEmpty() ? "No attachments registered." : "Attachments (" + all.size() + "):");
		for (Attachment a : all) for (String line : a.describe()) sb.append('\n').append(line);
		String text = sb.toString();
		SkLog.info("{}", text);
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return all.size();
	}

	static int listProcessors(CommandContext<CommandSourceStack> c) {
		List<String> procs = ProcessorRegistry.global().ids(), feats = Features.ids();
		String text = "Named block processors (" + procs.size() + "): " + String.join(", ", procs)
				+ "\nNamed features (" + feats.size() + "): " + String.join(", ", feats);
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return procs.size() + feats.size();
	}

	static int dumpPieces(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerLevel level = c.getSource().getLevel();
		BlockPos pos = c.getSource().getPlayerOrException().blockPosition();
		Registry<Structure> structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		StringBuilder log = new StringBuilder();
		List<String> summary = new ArrayList<>();
		for (Structure s : level.structureManager().getAllStructuresAt(pos).keySet()) {
			StructureStart start = level.structureManager().getStructureAt(pos, s);
			if (start == null || !start.isValid()) continue;
			Identifier sid = structures.getKey(s);
			int attached = 0;
			log.append('\n').append(sid).append(" (start chunk ").append(start.getChunkPos()).append(", ").append(start.getPieces().size()).append(" pieces)");
			for (StructurePiece p : start.getPieces()) {
				Identifier type = BuiltInRegistries.STRUCTURE_PIECE.getKey(p.getType());
				BoundingBox b = p.getBoundingBox();
				String extra = p instanceof BlueprintPiece bp ? " blueprint " + bp.data().blueprintId() + (bp.attachmentId() != null ? " via attachment " + bp.attachmentId() : "") : "";
				if (p instanceof BlueprintPiece bp && bp.attachmentId() != null) attached++;
				log.append("\n  ").append(type).append(b.isInside(pos) ? " (you are here)" : "").append(" [").append(b.minX()).append(',').append(b.minY()).append(',').append(b.minZ())
						.append(" .. ").append(b.maxX()).append(',').append(b.maxY()).append(',').append(b.maxZ()).append(']').append(extra);
			}
			summary.add(sid + ": " + start.getPieces().size() + " piece(s), " + attached + " attached");
		}
		if (summary.isEmpty()) throw fail("You are not inside any structure's bounding box");
		SkLog.info("Structure pieces at {}:{}", pos.toShortString(), log);
		String text = String.join("\n", summary) + "\nPiece types and boxes written to the log.";
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return summary.size();
	}

	static int graph(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		RoomLayout last = ThemeRegistry.global().last();
		if (last == null) throw fail("No room layout generated yet in this session (generate a theme structure or use /structurekit place theme)");
		List<String> lines = last.describe();
		SkLog.info("Last room graph:\n{}", String.join("\n", lines));
		c.getSource().sendSuccess(() -> Component.literal(lines.get(0) + "\nFull graph written to the log."), false);
		return last.rooms().size();
	}
}
