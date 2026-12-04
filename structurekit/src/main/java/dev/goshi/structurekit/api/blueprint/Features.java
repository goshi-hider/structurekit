package dev.goshi.structurekit.api.blueprint;

import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

public final class Features {
	private static final ConcurrentSkipListMap<String, Feature> BY_ID = new ConcurrentSkipListMap<>();
	private static volatile boolean frozen;

	private Features() {
	}

	public static synchronized Feature register(Identifier id, Feature feature) {
		if (id == null || feature == null) throw new IllegalArgumentException("Feature id and feature must not be null");
		if (frozen) throw new IllegalStateException("Cannot register feature " + id + ": registries are frozen (register during mod initialisation)");
		if (BY_ID.putIfAbsent(id.toString(), feature) != null) throw new IllegalStateException("A feature with id " + id + " is already registered");
		return feature;
	}

	public static Optional<Feature> find(Identifier id) {
		return Optional.ofNullable(BY_ID.get(id.toString()));
	}

	public static List<String> ids() {
		return List.copyOf(BY_ID.keySet());
	}

	public static synchronized void freeze() {
		frozen = true;
	}
}
