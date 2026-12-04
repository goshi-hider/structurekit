package dev.goshi.structurekit.internal.structure;

import dev.goshi.structurekit.api.structure.StructureDefinition;
import dev.goshi.structurekit.api.structure.StructureException;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

public final class StructureRegistry {
	private static final StructureRegistry GLOBAL = new StructureRegistry();

	private final ConcurrentSkipListMap<String, StructureDefinition> byId = new ConcurrentSkipListMap<>();
	private volatile boolean frozen;

	public static StructureRegistry global() { return GLOBAL; }

	public synchronized void add(StructureDefinition def) {
		if (frozen) throw new StructureException("Structure " + def.id() + ": cannot register, registries are frozen (register during mod initialisation)");
		if (byId.putIfAbsent(def.id().toString(), def) != null) throw new StructureException("Structure " + def.id() + ": id: already registered");
	}

	public Optional<StructureDefinition> find(Identifier id) { return Optional.ofNullable(byId.get(id.toString())); }

	public List<StructureDefinition> all() { return List.copyOf(byId.values()); }

	public synchronized void freeze() { frozen = true; }
}
