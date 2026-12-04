package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.blueprint.SkRandom;
import dev.goshi.structurekit.api.condition.ConditionPhase;
import dev.goshi.structurekit.api.condition.Difficulty;
import dev.goshi.structurekit.internal.condition.Facts;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.function.Predicate;
import java.util.function.Supplier;

public final class McFacts {
	private static final long SITE_SALT = 0x51735EEDL;

	private McFacts() {
	}

	private static Facts base(ConditionPhase phase) {
		return new Facts(phase).mods(FabricLoader.getInstance()::isModLoaded).config(StructureKit.config());
	}

	public static Facts poolLoad(Identifier pool) {
		return base(ConditionPhase.POOL_LOAD).pool(pool);
	}

	public static Facts placement(WorldGenLevel level, Identifier pool, int x, int y, int z) {
		BlockPos at = new BlockPos(x, y, z);
		Supplier<Holder<Biome>> biome = memo(() -> level.getBiome(at));
		Facts f = base(ConditionPhase.PIECE_PLACEMENT)
				.dimension(level.getLevel().dimension().identifier())
				.pos(x, y, z)
				.seed(SkRandom.hash(level.getSeed(), x, y, z, (int) SITE_SALT))
				.difficulty(() -> difficulty(level.getDifficulty()));
		biomeFacts(f, biome);
		if (pool != null) f.pool(pool);
		return f;
	}

	public static Facts structureStart(Structure.GenerationContext ctx, int x, int y, int z) {
		Supplier<Holder<Biome>> biome = memo(() -> ctx.biomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z)));
		Facts f = base(ConditionPhase.STRUCTURE_START)
				.pos(x, y, z)
				.seed(SkRandom.hash(ctx.seed(), x, y, z, (int) SITE_SALT))
				.dimension(SkWorlds.dimensionOf(ctx.chunkGenerator()))
				.difficulty(() -> {
					MinecraftServer s = SkWorlds.server();
					return s == null ? null : difficulty(s.getWorldData().getDifficulty());
				});
		biomeFacts(f, biome);
		return f;
	}

	private static void biomeFacts(Facts f, Supplier<Holder<Biome>> biome) {
		Predicate<Identifier> tags = tag -> biome.get().is(TagKey.create(Registries.BIOME, tag));
		f.biome(() -> biome.get().unwrapKey().map(k -> k.identifier()).orElse(null), tags);
	}

	public static Difficulty difficulty(net.minecraft.world.Difficulty d) {
		if (d == null) return null;
		return switch (d) {
			case PEACEFUL -> Difficulty.PEACEFUL;
			case EASY -> Difficulty.EASY;
			case NORMAL -> Difficulty.NORMAL;
			case HARD -> Difficulty.HARD;
		};
	}

	private static <T> Supplier<T> memo(Supplier<T> s) {
		return new Supplier<>() {
			private T value;
			private boolean done;

			@Override
			public T get() {
				if (!done) {
					value = s.get();
					done = true;
				}
				return value;
			}
		};
	}
}
