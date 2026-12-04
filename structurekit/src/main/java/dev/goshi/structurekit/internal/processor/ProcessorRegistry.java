package dev.goshi.structurekit.internal.processor;

import dev.goshi.structurekit.api.processor.BlockProcessor;
import dev.goshi.structurekit.internal.SkLog;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;

public final class ProcessorRegistry {
	private static final ProcessorRegistry GLOBAL = new ProcessorRegistry();

	private final ConcurrentSkipListMap<String, BlockProcessor> byId = new ConcurrentSkipListMap<>();
	private final Set<String> warned = ConcurrentHashMap.newKeySet();
	private volatile boolean frozen;

	public static ProcessorRegistry global() { return GLOBAL; }

	public synchronized void add(Identifier id, BlockProcessor processor) {
		if (id == null || processor == null) throw new IllegalArgumentException("Processor id and processor must not be null");
		if (frozen) throw new IllegalStateException("Cannot register processor " + id + ": registries are frozen (register during mod initialisation)");
		if (byId.putIfAbsent(id.toString(), processor) != null) throw new IllegalStateException("A processor with id " + id + " is already registered");
	}

	public Optional<BlockProcessor> find(Identifier id) { return Optional.ofNullable(byId.get(id.toString())); }

	public BlockProcessor resolve(Identifier id) {
		BlockProcessor p = byId.get(id.toString());
		if (p == null && warned.add(id.toString())) SkLog.warn("Block processor {} is not registered (mod removed?); it does nothing", id);
		return p;
	}

	public List<String> ids() { return List.copyOf(byId.keySet()); }

	public synchronized void freeze() { frozen = true; }
}
