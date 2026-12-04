package dev.goshi.structurekit.api.blueprint;

import java.util.List;

public sealed interface BlockEntityData {
	record Loot(String lootTable, Long seed) implements BlockEntityData {}

	record Spawner(String entityId) implements BlockEntityData {}

	record Sign(List<String> front, List<String> back, boolean glowing) implements BlockEntityData {
		public Sign {
			front = List.copyOf(front);
			back = List.copyOf(back);
			if (front.size() > 4 || back.size() > 4) throw new BlueprintException("A sign has at most 4 lines per side");
		}
	}

	record Nbt(String snbt) implements BlockEntityData {
		public Nbt {
			if (snbt == null) throw new BlueprintException("Block entity NBT must not be null");
		}
	}
}
