package dev.goshi.structurekit.testmod;

import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.event.PieceSource;
import dev.goshi.structurekit.api.event.StructureKitEvents;
import dev.goshi.structurekit.api.inject.VillagePools;
import dev.goshi.structurekit.api.inject.VillageType;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

public final class StructureKitTestMod implements ModInitializer {
	public static final String MOD_ID = "structurekit_testmod";
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		StructureKit.registerBlueprint(MarketStall.BLUEPRINT);

		StructureKit.inject(id("stalls"))
				.into(VillagePools.houses(VillageType.values()))
				.priority(-5)
				.add(MarketStall.BLUEPRINT, 4)
				.register();
		StructureKit.inject(id("stalls_again"))
				.into(VillagePools.houses(VillageType.PLAINS))
				.add(MarketStall.BLUEPRINT, 4)
				.register();
		StructureKit.inject(id("fewer_small_houses"))
				.into(VillagePools.houses(VillageType.PLAINS))
				.setTemplateWeight(Identifier.withDefaultNamespace("village/plains/houses/plains_small_house_1"), 1)
				.register();

		AtomicBoolean seen = new AtomicBoolean();
		StructureKitEvents.PIECE_PLACED.register(ctx -> {
			if (ctx.source() == PieceSource.POOL_ELEMENT && ctx.blueprintId().equals(MarketStall.ID) && seen.compareAndSet(false, true)) {
				LOGGER.info("First market stall placed at {}, {}, {} from pool {}", ctx.x(), ctx.y(), ctx.z(), ctx.poolId());
			}
		});

		LOGGER.info("StructureKit test mod registered 1 blueprint and 3 injections into the village house pools");
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
