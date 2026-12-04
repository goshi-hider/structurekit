package dev.goshi.structurekit.api.structure;

import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Rot;
import net.minecraft.resources.Identifier;

public record PlacedPiece(Identifier blueprintId, Box bounds, int x, int y, int z, Rot rotation) {}
