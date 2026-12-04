package dev.goshi.structurekit.api.room;

import dev.goshi.structurekit.api.blueprint.Blueprint;

public final class RoomGeneratorTestAccess {
	private RoomGeneratorTestAccess() {}

	public static Blueprint entry() { return RoomGeneratorTest.ENTRY; }

	public static Blueprint hall() { return RoomGeneratorTest.HALL; }
}
