package dev.goshi.structurekit.example;

import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.attach.Anchor;
import dev.goshi.structurekit.api.attach.VanillaPieces;
import dev.goshi.structurekit.api.attach.VanillaStructures;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Features;
import dev.goshi.structurekit.api.preset.BastionLike;
import dev.goshi.structurekit.api.preset.DungeonSmall;
import dev.goshi.structurekit.api.preset.StrongholdLike;
import dev.goshi.structurekit.api.processor.BlockProcessor;
import dev.goshi.structurekit.api.processor.Processors;
import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.example.attachments.Brazier;
import dev.goshi.structurekit.example.attachments.DesertCamp;
import dev.goshi.structurekit.example.attachments.HiddenStudy;
import dev.goshi.structurekit.example.attachments.MineCache;
import dev.goshi.structurekit.api.blueprint.LootTables;
import dev.goshi.structurekit.api.condition.Condition;
import dev.goshi.structurekit.api.condition.Conditions;
import dev.goshi.structurekit.api.condition.Difficulty;
import dev.goshi.structurekit.api.inject.VillageType;
import dev.goshi.structurekit.api.structure.GenStep;
import dev.goshi.structurekit.api.structure.HeightRule;
import dev.goshi.structurekit.api.structure.LootHook;
import dev.goshi.structurekit.api.structure.Placement;
import dev.goshi.structurekit.api.structure.SpawnArea;
import dev.goshi.structurekit.api.structure.SpawnGroup;
import dev.goshi.structurekit.api.structure.TerrainAdaptation;
import dev.goshi.structurekit.api.inject.OutpostPools;
import dev.goshi.structurekit.api.inject.VillagePools;
import dev.goshi.structurekit.example.blueprints.AsciiShrine;
import dev.goshi.structurekit.example.blueprints.CozyHouse;
import dev.goshi.structurekit.example.blueprints.Showcase;
import dev.goshi.structurekit.example.structures.DungeonRooms;
import dev.goshi.structurekit.example.structures.RuinedTower;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import dev.goshi.structurekit.example.blueprints.WishingWell;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class StructureKitExample implements ModInitializer {
	public static final String MOD_ID = "structurekit_example";
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		StructureKit.registerBlueprint(CozyHouse.BLUEPRINT);
		StructureKit.registerBlueprint(AsciiShrine.BLUEPRINT);
		StructureKit.registerBlueprint(Showcase.BLUEPRINT);

		StructureKit.inject(id("cozy_house_in_villages"))
				.into(VillagePools.allHousesIncludingZombie())
				.add(CozyHouse.BLUEPRINT, 5, o -> o.villagerAt(3, 0, 3))
				.register();

		StructureKit.inject(id("shrine_at_outposts"))
				.into(OutpostPools.features())
				.add(AsciiShrine.BLUEPRINT, 2)
				.register();

		StructureKit.inject(id("shrine_in_cold_villages"))
				.into(VillagePools.houses(VillageType.ALL))
				.when(Conditions.villageVariant(VillageType.SNOWY, VillageType.TAIGA))
				.add(AsciiShrine.BLUEPRINT, 1)
				.register();

		Blueprint well = StructureKit.registerBlueprint(WishingWell.load());
		StructureKit.inject(id("wishing_well_in_villages"))
				.into(VillagePools.houses(VillageType.ALL))
				.add(well, 2)
				.register();

		Condition notPeaceful = Conditions.register(id("not_peaceful"), Conditions.difficultyAtLeast(Difficulty.EASY));

		StructureKit.registerBlueprint(RuinedTower.BLUEPRINT);
		StructureKit.structure(RuinedTower.ID)
				.blueprint(RuinedTower.BLUEPRINT)
				.biomeTags(Identifier.withDefaultNamespace("is_forest"), Identifier.withDefaultNamespace("is_taiga"))
				.placement(Placement.randomSpread(24, 8))
				.height(HeightRule.surface())
				.terrain(TerrainAdaptation.BEARD_THIN)
				.avoidWater()
				.when(notPeaceful)
				.spawns(SpawnGroup.MONSTER, SpawnArea.STRUCTURE, s -> s
						.add("minecraft:skeleton", 10, 1, 2)
						.add("minecraft:zombie", 8, 1, 3)
						.add("minecraft:spider", 4, 1, 1))
				.loot(LootHook.replace(LootTables.SIMPLE_DUNGEON, LootTables.of("minecraft:chests/ruined_portal")))
				.processors(Processors.decay(0.08), Processors.mossify(0.2))
				.afterStructure(ctx -> LOGGER.debug("Ruined tower {} written into chunk box {}", ctx.structureBounds(), ctx.chunkBox()))
				.register();

		for (Blueprint room : DungeonRooms.ALL) StructureKit.registerBlueprint(room);
		StructureKit.registerTheme(DungeonRooms.THEME);
		StructureKit.structure(id("dungeon"))
				.theme(DungeonRooms.THEME)
				.biomeTags(Identifier.withDefaultNamespace("is_overworld"))
				.placement(Placement.randomSpread(36, 12))
				.step(GenStep.UNDERGROUND_STRUCTURES)
				.height(HeightRule.fixedY(-30, 4))
				.dimensions(Conditions.OVERWORLD)
				.spawns(SpawnGroup.MONSTER, SpawnArea.PIECE, s -> s
						.add("minecraft:zombie", 10, 2, 4)
						.add("minecraft:skeleton", 6, 1, 2))
				.register();

		BlockProcessor cobwebs = (ctx, block) -> block.isAir() && ctx.localY() >= 3 && ctx.roll() < 0.04 ? BlockDef.of("minecraft:cobweb") : block;
		Processors.register(id("cobwebs"), Processors.named("cobwebs 4%", cobwebs));
		Features.register(id("brazier"), Brazier.FEATURE);
		StrongholdLike.structure(id("keep")).register();
		BastionLike.structure(id("citadel")).register();
		DungeonSmall.structure(id("crypt"))
				.placement(Placement.randomSpread(28, 8))
				.processors(Processors.mossify(0.25), Processors.ref(id("cobwebs")), Processors.lootFiller(LootTables.SIMPLE_DUNGEON, 0.5))
				.register();

		StructureKit.registerBlueprint(HiddenStudy.BLUEPRINT);
		StructureKit.registerBlueprint(MineCache.BLUEPRINT);
		StructureKit.registerBlueprint(DesertCamp.BLUEPRINT);
		StructureKit.attach(id("stronghold_study"))
				.to(VanillaStructures.STRONGHOLD)
				.add(HiddenStudy.BLUEPRINT, 1)
				.anchor(Anchor.piece(VanillaPieces.STRONGHOLD_STRAIGHT))
				.count(1, 3)
				.register();
		StructureKit.attach(id("mineshaft_cache"))
				.to(VanillaStructures.mineshafts())
				.add(MineCache.BLUEPRINT, 1)
				.anchor(Anchor.openPiece(-1, VanillaPieces.MINESHAFT_CORRIDOR))
				.chance(0.75)
				.count(1, 2)
				.processors(Processors.lootFiller(LootTables.of("minecraft:chests/abandoned_mineshaft"), 1.0))
				.register();
		StructureKit.attach(id("pyramid_camp"))
				.to(VanillaStructures.DESERT_PYRAMID)
				.add(DesertCamp.BLUEPRINT, 1)
				.anchor(Anchor.besideOnSurface(4))
				.when(notPeaceful)
				.register();

		ExampleEvents.register();

		LOGGER.info("StructureKit example registered {} blueprints, 4 injections, 5 structures, 3 attachments, 3 event listeners; try /structurekit list structures",
				StructureKit.blueprintIds().size());
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
