package dev.goshi.structurekit.api.event;

import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Rot;
import net.minecraft.resources.Identifier;

import java.util.Set;

public record RoomSelection(Identifier themeId, long layoutSeed, Identifier blueprintId, Set<String> tags, boolean start, boolean cap,
							Rot rotation, Box bounds, int depth, Identifier parentId, int roomsSoFar) {
}
