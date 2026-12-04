package dev.goshi.structurekit.internal;

import dev.goshi.structurekit.api.StructureKit;
import dev.goshi.structurekit.api.StructureKitConfig;
import dev.goshi.structurekit.internal.inject.InjectionRegistry;
import dev.goshi.structurekit.internal.mc.PoolInjector;
import dev.goshi.structurekit.internal.mc.SkCommands;
import dev.goshi.structurekit.internal.mc.SkPieceTypes;
import dev.goshi.structurekit.internal.mc.SkWorlds;
import dev.goshi.structurekit.internal.mc.StructureRegistrar;
import dev.goshi.structurekit.internal.room.ThemeRegistry;
import dev.goshi.structurekit.internal.structure.StructureRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class StructureKitMod implements ModInitializer {
	@Override
	public void onInitialize() {
		ConfigManager.load();

		String version = FabricLoader.getInstance()
				.getModContainer(StructureKit.MOD_ID)
				.map(c -> c.getMetadata().getVersion().getFriendlyString())
				.orElse("unknown");
		StructureKitConfig config = StructureKit.config();

		SkLog.info("StructureKit {} initialised (disableInjections={}, debugLogging={}, retryBudget={})",
				version, config.disableInjections(), config.debugLogging(), config.retryBudget());
		SkLog.debug(() -> "Debug logging is enabled.");

		SkPieceTypes.register();
		SkCommands.register();
		PoolInjector.register();
		StructureRegistrar.register();
		SkWorlds.register();

		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			StructureRegistrar.freezeAll();
			InjectionRegistry.global().freeze();
			SkLog.info("Registries frozen: {} blueprint(s), {} pool injection(s), {} structure(s), {} theme(s), {} attachment(s), {} named processor(s)",
					BlueprintRegistry.ids().size(), InjectionRegistry.global().all().size(),
					StructureRegistry.global().all().size(), ThemeRegistry.global().ids().size(),
					dev.goshi.structurekit.internal.attach.AttachmentRegistry.global().all().size(),
					dev.goshi.structurekit.internal.processor.ProcessorRegistry.global().ids().size());
		});
	}
}
