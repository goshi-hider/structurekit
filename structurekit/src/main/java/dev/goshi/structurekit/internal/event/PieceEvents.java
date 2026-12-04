package dev.goshi.structurekit.internal.event;

import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.event.PiecePlacedContext;
import dev.goshi.structurekit.api.event.PieceSource;
import dev.goshi.structurekit.api.event.StructureKitEvents;
import dev.goshi.structurekit.internal.piece.PieceData;
import dev.goshi.structurekit.internal.structure.ClippedBlockWorld;
import net.minecraft.resources.Identifier;

public final class PieceEvents {
	private PieceEvents() {
	}

	public static void placed(PieceData d, PieceSource source, Identifier structureId, Identifier attachmentId, Box chunk, BlockWorld world, Object platform) {
		placed(d.blueprintId(), source, structureId, attachmentId, null, d.x(), d.y(), d.z(), d.rot(), d.mirror(), d.seed(), d.bounds(), chunk, world, platform);
	}

	public static void placed(Identifier blueprintId, PieceSource source, Identifier structureId, Identifier attachmentId, Identifier poolId,
							  int x, int y, int z, Rot rot, Mirror mirror, long seed, Box pieceBounds, Box chunk, BlockWorld world, Object platform) {
		Box clip = chunk.intersection(pieceBounds);
		if (clip == null) return;
		StructureKitEvents.PIECE_PLACED.invoker().onPiecePlaced(new PiecePlacedContext(blueprintId, source, structureId, attachmentId, poolId,
				x, y, z, rot, mirror, seed, pieceBounds, clip, new ClippedBlockWorld(world, clip), platform));
	}
}
