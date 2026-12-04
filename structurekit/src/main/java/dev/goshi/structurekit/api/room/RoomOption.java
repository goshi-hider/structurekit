package dev.goshi.structurekit.api.room;

@FunctionalInterface
public interface RoomOption {
	void apply(Room.Draft draft);
}
