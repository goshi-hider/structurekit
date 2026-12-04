package dev.goshi.structurekit.api.blueprint;

public final class LootTables {
	public static final LootRef SIMPLE_DUNGEON = new LootRef("minecraft:chests/simple_dungeon");
	public static final LootRef VILLAGE_HOUSE = new LootRef("minecraft:chests/village/village_plains_house");

	private LootTables() {
	}

	public static LootRef of(String id) {
		return new LootRef(id.indexOf(':') < 0 ? "minecraft:" + id : id);
	}
}
