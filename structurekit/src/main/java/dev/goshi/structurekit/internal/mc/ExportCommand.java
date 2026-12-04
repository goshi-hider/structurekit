package dev.goshi.structurekit.internal.mc;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.SkLog;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

final class ExportCommand {
	private ExportCommand() {
	}

	private static CommandSyntaxException fail(String message) {
		return new SimpleCommandExceptionType(Component.literal(message)).create();
	}

	static int export(CommandContext<CommandSourceStack> c, Identifier id, long seed) throws CommandSyntaxException {
		if (!StructureKit.config().enableExport()) {
			throw fail("Export is disabled. Set \"enableExport\": true in config/structurekit.json and restart.");
		}
		Blueprint bp = BlueprintRegistry.get(id).orElseThrow(() -> fail("No blueprint registered as " + id));
		BakedBlueprint baked;
		try {
			baked = bp.bake(seed, null, Rot.NONE, Mirror.NONE);
		} catch (BlueprintException e) {
			throw fail(e.getMessage());
		}
		ServerLevel level = c.getSource().getLevel();
		CompoundTag tag = new CompoundTag();
		ListTag palette = new ListTag(), blocks = new ListTag();
		Map<BlockState, Integer> index = new HashMap<>();
		int count = 0, skippedData = 0;
		for (int y = 0; y < baked.sizeY(); y++) {
			for (int z = 0; z < baked.sizeZ(); z++) {
				for (int x = 0; x < baked.sizeX(); x++) {
					BlockDef d = baked.blockAt(x, y, z);
					if (d == null) continue;
					BlockState state = McBlockWorld.stateOf(d, false);
					Integer i = index.get(state);
					if (i == null) {
						i = palette.size();
						index.put(state, i);
						palette.add(NbtUtils.writeBlockState(state));
					}
					CompoundTag b = new CompoundTag();
					b.put("pos", ints(x, y, z));
					b.putInt("state", i);
					BlockEntityData be = baked.blockEntityAt(x, y, z);
					if (be instanceof BlockEntityData.Loot loot) {
						CompoundTag nbt = new CompoundTag();
						nbt.putString("LootTable", loot.lootTable());
						if (loot.seed() != null) nbt.putLong("LootTableSeed", loot.seed());
						b.put("nbt", nbt);
					} else if (be instanceof BlockEntityData.Nbt raw) {
						try {
							b.put("nbt", net.minecraft.nbt.TagParser.parseCompoundFully(raw.snbt()));
						} catch (Exception e) {
							skippedData++;
						}
					} else if (be != null) {
						skippedData++;
					}
					blocks.add(b);
					count++;
				}
			}
		}
		tag.put("size", ints(baked.sizeX(), baked.sizeY(), baked.sizeZ()));
		tag.put("palette", palette);
		tag.put("blocks", blocks);
		tag.put("entities", new ListTag());
		NbtUtils.addCurrentDataVersion(tag);

		StructureTemplate template = new StructureTemplate();
		template.load(level.holderLookup(Registries.BLOCK), tag);
		StructureTemplateManager manager = level.getServer().getStructureTemplateManager();
		Path path;
		try {
			path = manager.worldTemplates().createAndValidatePathToStructure(id);
			if (!StructureTemplateManager.save(path, template, false)) throw new IOException("vanilla refused to save " + path);
		} catch (IOException | RuntimeException e) {
			SkLog.error("Export of " + id + " failed", e);
			throw fail("Export failed: " + e.getMessage());
		}
		manager.remove(id);
		int n = count, skipped = skippedData;
		Path p = path;
		c.getSource().sendSuccess(() -> Component.literal("Exported " + id + " (" + n + " blocks, seed " + seed + ") to " + p
				+ (skipped > 0 ? "; " + skipped + " block entit(ies) without loot were exported without their data" : "")
				+ ". Try /place template " + id), true);
		return n;
	}

	private static ListTag ints(int... v) {
		ListTag l = new ListTag();
		for (int i : v) l.add(IntTag.valueOf(i));
		return l;
	}
}
