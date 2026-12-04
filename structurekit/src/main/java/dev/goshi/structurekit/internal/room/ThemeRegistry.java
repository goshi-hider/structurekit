package dev.goshi.structurekit.internal.room;

import dev.goshi.structurekit.api.room.RoomLayout;
import dev.goshi.structurekit.api.room.Theme;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

public final class ThemeRegistry {
	private static final ThemeRegistry GLOBAL = new ThemeRegistry();

	private final ConcurrentSkipListMap<String, Theme> byId = new ConcurrentSkipListMap<>();
	private volatile boolean frozen;
	private volatile RoomLayout last;

	public static ThemeRegistry global() { return GLOBAL; }

	public synchronized Theme add(Theme theme) {
		Theme old = byId.get(theme.id().toString());
		if (old == theme) return theme;
		if (frozen) throw new IllegalStateException("Cannot register theme " + theme.id() + ": registries are frozen (register during mod initialisation)");
		if (old != null) throw new IllegalStateException("A different theme with id " + theme.id() + " is already registered");
		byId.put(theme.id().toString(), theme);
		return theme;
	}

	public Optional<Theme> find(Identifier id) { return Optional.ofNullable(byId.get(id.toString())); }

	public List<String> ids() { return List.copyOf(byId.keySet()); }

	public synchronized void freeze() { frozen = true; }

	public void recordLast(RoomLayout layout) { last = layout; }

	public RoomLayout last() { return last; }
}
