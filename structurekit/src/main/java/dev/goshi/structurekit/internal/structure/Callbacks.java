package dev.goshi.structurekit.internal.structure;

import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.structure.PieceCallback;
import dev.goshi.structurekit.api.structure.PieceContext;
import dev.goshi.structurekit.api.structure.PlacedPiece;
import dev.goshi.structurekit.api.structure.StructureCallback;
import dev.goshi.structurekit.api.structure.StructureContext;
import dev.goshi.structurekit.api.structure.StructureDefinition;
import dev.goshi.structurekit.internal.SkLog;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class Callbacks {
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private Callbacks() {
	}

	public static void piece(StructureDefinition def, PlacedPiece piece, int index, long seed, Box chunkBox, BlockWorld world, Object platform) {
		if (def.pieceCallbacks().isEmpty()) return;
		Box clip = chunkBox.intersection(piece.bounds());
		if (clip == null) return;
		BlockWorld clipped = new ClippedBlockWorld(world, clip);
		PieceContext ctx = new PieceContext() {
			@Override public PlacedPiece piece() { return piece; }
			@Override public int index() { return index; }
			@Override public Identifier structureId() { return def.id(); }
			@Override public Box chunkBox() { return clip; }
			@Override public BlockWorld world() { return clipped; }
			@Override public long seed() { return seed; }
			@Override public <T> Optional<T> platform(Class<T> type) { return type.isInstance(platform) ? Optional.of(type.cast(platform)) : Optional.empty(); }
		};
		for (PieceCallback cb : def.pieceCallbacks()) {
			try {
				cb.afterPiece(ctx);
			} catch (RuntimeException e) {
				if (WARNED.add("piece:" + def.id() + ":" + e.getClass().getName())) SkLog.error("A piece callback of structure " + def.id() + " threw; ignored", e);
			}
		}
	}

	public static void structure(StructureDefinition def, List<PlacedPiece> pieces, Box bounds, long seed, Box chunkBox, BlockWorld world, Object platform) {
		if (def.structureCallbacks().isEmpty()) return;
		Box clip = chunkBox.intersection(bounds);
		if (clip == null) return;
		BlockWorld clipped = new ClippedBlockWorld(world, clip);
		StructureContext ctx = new StructureContext() {
			@Override public Box structureBounds() { return bounds; }
			@Override public List<PlacedPiece> pieces() { return pieces; }
			@Override public Identifier structureId() { return def.id(); }
			@Override public Box chunkBox() { return clip; }
			@Override public BlockWorld world() { return clipped; }
			@Override public long seed() { return seed; }
			@Override public <T> Optional<T> platform(Class<T> type) { return type.isInstance(platform) ? Optional.of(type.cast(platform)) : Optional.empty(); }
		};
		for (StructureCallback cb : def.structureCallbacks()) {
			try {
				cb.afterStructure(ctx);
			} catch (RuntimeException e) {
				if (WARNED.add("structure:" + def.id() + ":" + e.getClass().getName())) SkLog.error("A structure callback of " + def.id() + " threw; ignored", e);
			}
		}
	}
}
