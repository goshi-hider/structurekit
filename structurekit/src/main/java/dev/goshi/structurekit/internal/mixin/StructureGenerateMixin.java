package dev.goshi.structurekit.internal.mixin;

import dev.goshi.structurekit.internal.mc.StructureStartHook;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(Structure.class)
abstract class StructureGenerateMixin {
	@Inject(method = "generate", at = @At("RETURN"), cancellable = true)
	private void structurekit$attach(Holder<Structure> holder, ResourceKey<Level> dimension, RegistryAccess registries, ChunkGenerator generator,
									 BiomeSource biomeSource, Climate.Sampler sampler, RandomState randomState, StructureTemplateManager templates,
									 long seed, ChunkPos chunkPos, int references, LevelHeightAccessor height, Predicate<Holder<Biome>> biomeTest,
									 CallbackInfoReturnable<StructureStart> cir) {
		StructureStart start = cir.getReturnValue();
		StructureStart out = StructureStartHook.apply(start, holder, dimension, registries, generator, biomeSource, sampler, randomState, templates,
				seed, chunkPos, height, biomeTest);
		if (out != start) cir.setReturnValue(out);
	}
}
