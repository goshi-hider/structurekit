package dev.goshi.structurekit.api.event;

import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Rot;
import net.minecraft.resources.Identifier;

import java.util.Optional;

public record PiecePlacedContext(Identifier blueprintId, PieceSource source, Identifier structureId, Identifier attachmentId, Identifier poolId,
								 int x, int y, int z, Rot rotation, Mirror mirror, long seed, Box pieceBounds, Box chunkBox, BlockWorld world,
								 Object platform) {
	public Optional<Identifier> structure() { return Optional.ofNullable(structureId); }

	public Optional<Identifier> attachment() { return Optional.ofNullable(attachmentId); }

	public Optional<Identifier> pool() { return Optional.ofNullable(poolId); }

	public <T> Optional<T> platform(Class<T> type) {
		return type.isInstance(platform) ? Optional.of(type.cast(platform)) : Optional.empty();
	}
}
