package dev.goshi.structurekit.internal.condition;

import dev.goshi.structurekit.api.condition.Condition;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

public final class ConditionRegistry {
	private static final ConditionRegistry GLOBAL = new ConditionRegistry();

	private final ConcurrentSkipListMap<String, Condition> byId = new ConcurrentSkipListMap<>();
	private volatile boolean frozen;

	public static ConditionRegistry global() { return GLOBAL; }

	public synchronized void add(Identifier id, Condition condition) {
		if (id == null || condition == null) throw new IllegalArgumentException("Condition id and condition must not be null");
		if (frozen) throw new IllegalStateException("Cannot register condition " + id + ": registries are frozen (register during mod initialisation)");
		if (byId.putIfAbsent(id.toString(), condition) != null) throw new IllegalStateException("A condition with id " + id + " is already registered");
	}

	public Optional<Condition> find(Identifier id) { return Optional.ofNullable(byId.get(id.toString())); }

	public List<String> ids() { return List.copyOf(byId.keySet()); }

	public synchronized void freeze() { frozen = true; }
}
