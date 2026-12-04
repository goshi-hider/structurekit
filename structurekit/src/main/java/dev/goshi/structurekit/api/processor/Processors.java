package dev.goshi.structurekit.api.processor;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.LootRef;
import dev.goshi.structurekit.internal.processor.ProcessorRegistry;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Processors {
	private Processors() {
	}

	private static final String[] KEEP_ON_DECAY = {"door", "bed", "chest", "barrel", "spawner", "sign", "torch", "lantern", "ladder",
			"trapdoor", "banner", "bell", "lectern", "furnace", "shulker", "hopper", "brewing", "anvil"};

	private static final Map<String, String> MOSSY = Map.ofEntries(
			Map.entry("minecraft:cobblestone", "minecraft:mossy_cobblestone"),
			Map.entry("minecraft:cobblestone_stairs", "minecraft:mossy_cobblestone_stairs"),
			Map.entry("minecraft:cobblestone_slab", "minecraft:mossy_cobblestone_slab"),
			Map.entry("minecraft:cobblestone_wall", "minecraft:mossy_cobblestone_wall"),
			Map.entry("minecraft:stone_bricks", "minecraft:mossy_stone_bricks"),
			Map.entry("minecraft:stone_brick_stairs", "minecraft:mossy_stone_brick_stairs"),
			Map.entry("minecraft:stone_brick_slab", "minecraft:mossy_stone_brick_slab"),
			Map.entry("minecraft:stone_brick_wall", "minecraft:mossy_stone_brick_wall"));

	private static final Map<String, String> CRACKED = Map.of(
			"minecraft:stone_bricks", "minecraft:cracked_stone_bricks",
			"minecraft:deepslate_bricks", "minecraft:cracked_deepslate_bricks",
			"minecraft:deepslate_tiles", "minecraft:cracked_deepslate_tiles",
			"minecraft:nether_bricks", "minecraft:cracked_nether_bricks",
			"minecraft:polished_blackstone_bricks", "minecraft:cracked_polished_blackstone_bricks");

	private static final Set<String> CONTAINERS = Set.of("minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel");

	public static BlockProcessor swap(String from, String to, double chance) {
		return swap(Map.of(full(from), full(to)), chance, "swap " + from + " -> " + to + " " + chance);
	}

	public static BlockProcessor swap(Map<String, String> pairs, double chance) {
		Map<String, String> m = new LinkedHashMap<>();
		pairs.forEach((k, v) -> m.put(full(k), full(v)));
		return swap(m, chance, "swap " + m.size() + " block(s) " + chance);
	}

	public static BlockProcessor mossify(double chance) {
		return swap(MOSSY, chance, "mossify " + chance);
	}

	public static BlockProcessor crack(double chance) {
		return swap(CRACKED, chance, "crack " + chance);
	}

	public static BlockProcessor decay(double chance) {
		checkChance(chance);
		return new BlockProcessor() {
			@Override
			public BlockDef process(ProcessorContext ctx, BlockDef block) {
				if (block.isAir() || ctx.localY() <= 0 || keepOnDecay(block.path())) return block;
				return ctx.roll() < chance ? null : block;
			}

			@Override
			public String describe() { return "decay " + chance; }
		};
	}

	public static BlockProcessor weighted(String from, Map<String, Integer> weights) {
		if (weights == null || weights.isEmpty()) throw new IllegalArgumentException("weighted(" + from + "): no options");
		String f = full(from);
		List<String> ids = new ArrayList<>();
		List<Integer> cumulative = new ArrayList<>();
		int total = 0;
		for (Map.Entry<String, Integer> e : new java.util.TreeMap<>(weights).entrySet()) {
			if (e.getValue() == null || e.getValue() < 1) throw new IllegalArgumentException("weighted(" + from + "): weight of " + e.getKey() + " must be at least 1");
			total += e.getValue();
			ids.add(full(e.getKey()));
			cumulative.add(total);
		}
		int sum = total;
		return new BlockProcessor() {
			@Override
			public BlockDef process(ProcessorContext ctx, BlockDef block) {
				if (!block.id().equals(f)) return block;
				int pick = (int) (ctx.roll() * sum);
				for (int i = 0; i < ids.size(); i++) if (pick < cumulative.get(i)) return block.withId(ids.get(i));
				return block;
			}

			@Override
			public String describe() { return "weighted " + f + " -> " + ids; }
		};
	}

	public static BlockProcessor lootFiller(LootRef table) {
		return lootFiller(table, 1.0);
	}

	public static BlockProcessor lootFiller(LootRef table, double chance) {
		if (table == null) throw new IllegalArgumentException("lootFiller: table must not be null");
		checkChance(chance);
		return new BlockProcessor() {
			@Override
			public BlockDef process(ProcessorContext ctx, BlockDef block) { return block; }

			@Override
			public BlockEntityData blockEntity(ProcessorContext ctx, BlockDef block, BlockEntityData current) {
				if (current != null || !CONTAINERS.contains(block.id())) return current;
				return ctx.roll() < chance ? new BlockEntityData.Loot(table.id(), null) : null;
			}

			@Override
			public String describe() { return "lootFiller " + table.id() + " " + chance; }
		};
	}

	public static BlockProcessor named(String description, BlockProcessor processor) {
		if (processor == null) throw new IllegalArgumentException("named(" + description + "): processor is null");
		return new BlockProcessor() {
			@Override
			public BlockDef process(ProcessorContext ctx, BlockDef block) { return processor.process(ctx, block); }

			@Override
			public BlockEntityData blockEntity(ProcessorContext ctx, BlockDef block, BlockEntityData current) {
				return processor.blockEntity(ctx, block, current);
			}

			@Override
			public String describe() { return description; }
		};
	}

	public static BlockProcessor register(Identifier id, BlockProcessor processor) {
		ProcessorRegistry.global().add(id, processor);
		return processor;
	}

	public static BlockProcessor ref(Identifier id) {
		return new BlockProcessor() {
			@Override
			public BlockDef process(ProcessorContext ctx, BlockDef block) {
				BlockProcessor p = ProcessorRegistry.global().resolve(id);
				return p == null ? block : p.process(ctx, block);
			}

			@Override
			public BlockEntityData blockEntity(ProcessorContext ctx, BlockDef block, BlockEntityData current) {
				BlockProcessor p = ProcessorRegistry.global().resolve(id);
				return p == null ? current : p.blockEntity(ctx, block, current);
			}

			@Override
			public String describe() { return "ref " + id; }
		};
	}

	private static BlockProcessor swap(Map<String, String> pairs, double chance, String description) {
		checkChance(chance);
		Map<String, String> m = Map.copyOf(pairs);
		return new BlockProcessor() {
			@Override
			public BlockDef process(ProcessorContext ctx, BlockDef block) {
				String to = m.get(block.id());
				return to != null && ctx.roll() < chance ? block.withId(to) : block;
			}

			@Override
			public String describe() { return description; }
		};
	}

	static boolean keepOnDecay(String path) {
		for (String k : KEEP_ON_DECAY) if (path.contains(k)) return true;
		return false;
	}

	private static void checkChance(double chance) {
		if (!(chance >= 0 && chance <= 1)) throw new IllegalArgumentException("chance must be in [0, 1], got " + chance);
	}

	private static String full(String id) {
		if (id == null || id.isBlank()) throw new IllegalArgumentException("block id must not be empty");
		return id.indexOf(':') < 0 ? "minecraft:" + id : id;
	}
}
