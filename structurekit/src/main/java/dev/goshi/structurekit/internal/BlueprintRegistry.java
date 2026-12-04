package dev.goshi.structurekit.internal;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import net.minecraft.resources.Identifier;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

public final class BlueprintRegistry {
	private static final BlueprintRegistry GLOBAL = new BlueprintRegistry();

	private final ConcurrentSkipListMap<String, Blueprint> byId = new ConcurrentSkipListMap<>();
	private volatile boolean frozen;

	public BlueprintRegistry() {
	}

	public static BlueprintRegistry global() { return GLOBAL; }

	public synchronized Blueprint add(Blueprint blueprint) {
		if (frozen) {
			throw new BlueprintException("Cannot register blueprint " + blueprint.id()
					+ ": the registry is frozen (register blueprints during mod initialisation, before a world loads)");
		}
		if (byId.putIfAbsent(blueprint.id().toString(), blueprint) != null) {
			throw new BlueprintException("A blueprint with id " + blueprint.id() + " is already registered");
		}
		return blueprint;
	}

	public synchronized void freeze() { frozen = true; }

	public boolean isFrozen() { return frozen; }

	public Optional<Blueprint> find(Identifier id) { return Optional.ofNullable(byId.get(id.toString())); }

	public List<Blueprint> withTag(String tag) {
		return byId.values().stream().filter(b -> b.tags().contains(tag)).toList();
	}

	public List<String> allTags() {
		return byId.values().stream().flatMap(b -> b.tags().stream()).distinct().sorted().toList();
	}

	public List<String> idList() { return List.copyOf(byId.keySet()); }

	public Collection<Blueprint> values() { return List.copyOf(byId.values()); }

	public static Blueprint register(Blueprint blueprint) { return GLOBAL.add(blueprint); }

	public static Optional<Blueprint> get(Identifier id) { return GLOBAL.find(id); }

	public static List<String> ids() { return GLOBAL.idList(); }

	public static Collection<Blueprint> all() { return GLOBAL.values(); }
}
