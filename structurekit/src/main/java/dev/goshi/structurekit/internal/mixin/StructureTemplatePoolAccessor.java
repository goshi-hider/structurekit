package dev.goshi.structurekit.internal.mixin;

import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(StructureTemplatePool.class)
public interface StructureTemplatePoolAccessor {
	@Accessor("rawTemplates")
	List<Pair<StructurePoolElement, Integer>> structurekit$getRawTemplates();

	@Mutable
	@Accessor("rawTemplates")
	void structurekit$setRawTemplates(List<Pair<StructurePoolElement, Integer>> raw);

	@Accessor("templates")
	ObjectArrayList<StructurePoolElement> structurekit$getTemplates();

	@Accessor("maxSize")
	void structurekit$setMaxSize(int maxSize);
}
