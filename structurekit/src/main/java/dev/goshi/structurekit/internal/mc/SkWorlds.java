package dev.goshi.structurekit.internal.mc;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.chunk.ChunkGenerator;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

public final class SkWorlds {
	private static final Map<ChunkGenerator, Identifier> DIMENSIONS = Collections.synchronizedMap(new WeakHashMap<>());
	private static volatile MinecraftServer server;

	private SkWorlds() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTING.register(s -> {
			server = s;
			s.registryAccess().lookupOrThrow(Registries.LEVEL_STEM).entrySet()
					.forEach(e -> DIMENSIONS.put(e.getValue().generator(), e.getKey().identifier()));
		});
		ServerLevelEvents.LOAD.register((s, level) -> DIMENSIONS.put(level.getChunkSource().getGenerator(), level.dimension().identifier()));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			if (server == s) server = null;
		});
	}

	public static Identifier dimensionOf(ChunkGenerator generator) {
		return DIMENSIONS.get(generator);
	}

	public static MinecraftServer server() {
		return server;
	}
}
