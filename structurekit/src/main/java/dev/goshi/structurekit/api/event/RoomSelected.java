package dev.goshi.structurekit.api.event;

@FunctionalInterface
public interface RoomSelected {
	boolean allow(RoomSelection selection);
}
