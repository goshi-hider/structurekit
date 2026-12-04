package dev.goshi.structurekit.api.nbt;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.api.blueprint.Role;

import java.util.HashMap;
import java.util.Map;

public final class NbtOptions {
	public static final NbtOptions DEFAULT = new NbtOptions(false, true, true, -1, Map.of());

	private final boolean ignoreAir;
	private final boolean blockEntities;
	private final boolean entities;
	private final int paletteIndex;
	private final Map<String, Role> roles;

	private NbtOptions(boolean ignoreAir, boolean blockEntities, boolean entities, int paletteIndex, Map<String, Role> roles) {
		this.ignoreAir = ignoreAir;
		this.blockEntities = blockEntities;
		this.entities = entities;
		this.paletteIndex = paletteIndex;
		this.roles = Map.copyOf(roles);
	}

	public NbtOptions ignoreAir() { return new NbtOptions(true, blockEntities, entities, paletteIndex, roles); }

	public NbtOptions withoutBlockEntities() { return new NbtOptions(ignoreAir, false, entities, paletteIndex, roles); }

	public NbtOptions withoutEntities() { return new NbtOptions(ignoreAir, blockEntities, false, paletteIndex, roles); }

	public NbtOptions palette(int index) {
		if (index < 0) throw new BlueprintException("Palette index must be >= 0");
		return new NbtOptions(ignoreAir, blockEntities, entities, index, roles);
	}

	public NbtOptions role(String blockId, Role role) {
		if (role == null) throw new BlueprintException("Role must not be null");
		Map<String, Role> m = new HashMap<>(roles);
		m.put(BlockDef.of(blockId).id(), role);
		return new NbtOptions(ignoreAir, blockEntities, entities, paletteIndex, m);
	}

	public boolean ignoresAir() { return ignoreAir; }

	public boolean keepsBlockEntities() { return blockEntities; }

	public boolean keepsEntities() { return entities; }

	public int paletteIndex() { return paletteIndex; }

	public Map<String, Role> roles() { return roles; }
}
