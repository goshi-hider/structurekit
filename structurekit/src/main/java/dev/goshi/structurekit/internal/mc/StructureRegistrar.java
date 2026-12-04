package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.api.structure.Placement;
import dev.goshi.structurekit.api.structure.SpawnArea;
import dev.goshi.structurekit.api.structure.SpawnGroup;
import dev.goshi.structurekit.api.structure.SpawnList;
import dev.goshi.structurekit.api.structure.StructureDefinition;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.SkLog;
import dev.goshi.structurekit.internal.condition.ConditionRegistry;
import dev.goshi.structurekit.internal.processor.ProcessorRegistry;
import dev.goshi.structurekit.internal.room.ThemeRegistry;
import dev.goshi.structurekit.internal.structure.StructureRegistry;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class StructureRegistrar {
	private StructureRegistrar() {
	}

	public static void register() {
		DynamicRegistrySetupCallback.EVENT.register(view -> {
			Optional<Registry<Structure>> structures = view.getOptional(Registries.STRUCTURE);
			Optional<Registry<StructureSet>> sets = view.getOptional(Registries.STRUCTURE_SET);
			Optional<Registry<Biome>> biomes = view.getOptional(Registries.BIOME);
			if (structures.isEmpty() || sets.isEmpty() || biomes.isEmpty()) return;
			freezeAll();
			List<StructureDefinition> defs = StructureRegistry.global().all();
			if (defs.isEmpty()) return;
			if (!(structures.get() instanceof WritableRegistry<Structure> sw) || !(sets.get() instanceof WritableRegistry<StructureSet> setw)) {
				SkLog.warn("Structure registries are not writable during setup; {} StructureKit structure(s) will not generate", defs.size());
				return;
			}
			int ok = 0;
			for (StructureDefinition def : defs) {
				try {
					add(def, sw, setw, biomes.get());
					ok++;
				} catch (RuntimeException e) {
					SkLog.error("Could not register structure " + def.id() + "; it will not generate", e);
				}
			}
			SkLog.info("Registered {} StructureKit structure(s) and structure set(s)", ok);
		});
	}

	public static void freezeAll() {
		BlueprintRegistry.global().freeze();
		StructureRegistry.global().freeze();
		ThemeRegistry.global().freeze();
		ConditionRegistry.global().freeze();
		ProcessorRegistry.global().freeze();
		dev.goshi.structurekit.api.blueprint.Features.freeze();
		dev.goshi.structurekit.internal.attach.AttachmentRegistry.global().freeze();
	}

	private static void add(StructureDefinition def, WritableRegistry<Structure> structures, WritableRegistry<StructureSet> sets, Registry<Biome> biomes) {
		LazyBiomeSet biomeSet = new LazyBiomeSet(biomes, def.biomeTags(), def.biomes(), def.biomeFilter(), def.id().toString());
		Structure.StructureSettings settings = new Structure.StructureSettings(biomeSet, spawns(def), step(def), terrain(def));
		KitStructure structure = new KitStructure(settings, def.id());
		Holder.Reference<Structure> holder = structures.register(ResourceKey.create(Registries.STRUCTURE, def.id()), structure, RegistrationInfo.BUILT_IN);
		StructureSet set = new StructureSet(holder, placement(def, biomes));
		sets.register(ResourceKey.create(Registries.STRUCTURE_SET, def.id()), set, RegistrationInfo.BUILT_IN);
	}

	private static StructurePlacement placement(StructureDefinition def, Registry<Biome> biomes) {
		Placement p = def.placement();
		int salt = p.salt() != null ? p.salt() : (def.id().toString().hashCode() & 0x7fffffff);
		return switch (p.kind()) {
			case RANDOM_SPREAD -> new RandomSpreadStructurePlacement(Vec3i.ZERO, AbstractSpreadingStructurePlacement.FrequencyReductionMethod.DEFAULT,
					p.frequency(), salt, Optional.empty(), p.spacing(), p.separation(), p.isTriangular() ? RandomSpreadType.TRIANGULAR : RandomSpreadType.LINEAR);
			case CONCENTRIC_RINGS -> new ConcentricRingsStructurePlacement(Vec3i.ZERO, AbstractSpreadingStructurePlacement.FrequencyReductionMethod.DEFAULT,
					p.frequency(), salt, Optional.empty(), p.distance(), p.spread(), p.count(),
					new LazyBiomeSet(biomes, p.preferredBiomeTags().isEmpty() ? def.biomeTags() : p.preferredBiomeTags(),
							p.preferredBiomeTags().isEmpty() ? def.biomes() : List.of(), null, def.id() + " (preferred)"));
		};
	}

	private static Map<MobCategory, StructureSpawnOverride> spawns(StructureDefinition def) {
		Map<MobCategory, StructureSpawnOverride> out = new EnumMap<>(MobCategory.class);
		for (Map.Entry<SpawnGroup, StructureDefinition.SpawnOverride> e : def.spawns().entrySet()) {
			WeightedList.Builder<MobSpawnSettings.SpawnerData> list = WeightedList.builder();
			for (SpawnList.Entry s : e.getValue().entries()) {
				Identifier id = Identifier.tryParse(s.entityId());
				Optional<EntityType<?>> type = id == null ? Optional.empty() : BuiltInRegistries.ENTITY_TYPE.getOptional(id);
				if (type.isEmpty()) {
					SkLog.warn("Structure {}: spawn entry {} is not a known entity type; skipped", def.id(), s.entityId());
					continue;
				}
				list.add(new MobSpawnSettings.SpawnerData(type.get(), UniformInt.of(s.min(), s.max())), s.weight());
			}
			StructureSpawnOverride.BoundingBoxType box = e.getValue().area() == SpawnArea.PIECE
					? StructureSpawnOverride.BoundingBoxType.PIECE : StructureSpawnOverride.BoundingBoxType.STRUCTURE;
			out.put(MobCategory.valueOf(e.getKey().name()), new StructureSpawnOverride(box, list.build()));
		}
		return out;
	}

	private static GenerationStep.Decoration step(StructureDefinition def) {
		return GenerationStep.Decoration.valueOf(def.step().name());
	}

	private static TerrainAdjustment terrain(StructureDefinition def) {
		return TerrainAdjustment.valueOf(def.terrain().name());
	}
}
