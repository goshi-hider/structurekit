package dev.goshi.structurekit.api.event;

import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintPlacer;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.blueprint.SkRandom;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

public final class StructureGeneratedContext {
	public record PieceInfo(String type, Box box, Identifier blueprintId, Identifier attachmentId) {
	}

	public record AddedPiece(Blueprint blueprint, BakedBlueprint baked, int x, int y, int z, Box bounds) {
	}

	private final Identifier structureId, dimensionId;
	private final int chunkX, chunkZ;
	private final Box bounds, reach;
	private final List<PieceInfo> pieces;
	private final long seed;
	private final Predicate<Identifier> registered;
	private final List<AddedPiece> added = new ArrayList<>();
	private boolean cancelled;

	public StructureGeneratedContext(Identifier structureId, Identifier dimensionId, int chunkX, int chunkZ, Box bounds, List<PieceInfo> pieces,
									 long seed, Box reach, Predicate<Identifier> registered) {
		this.structureId = structureId;
		this.dimensionId = dimensionId;
		this.chunkX = chunkX;
		this.chunkZ = chunkZ;
		this.bounds = bounds;
		this.pieces = List.copyOf(pieces);
		this.seed = seed;
		this.reach = reach;
		this.registered = registered;
	}

	public Identifier structureId() { return structureId; }

	public Identifier dimensionId() { return dimensionId; }

	public int chunkX() { return chunkX; }

	public int chunkZ() { return chunkZ; }

	public Box bounds() { return bounds; }

	public List<PieceInfo> pieces() { return pieces; }

	public boolean hasStructureKitPieces() {
		for (PieceInfo p : pieces) if (p.blueprintId() != null) return true;
		return !added.isEmpty();
	}

	public long seed() { return seed; }

	public SkRandom random(long salt) { return new SkRandom(SkRandom.mix(seed ^ SkRandom.mix(salt))); }

	public Box reach() { return reach; }

	public void cancel() { cancelled = true; }

	public boolean isCancelled() { return cancelled; }

	public boolean isFree(Box box) {
		for (PieceInfo p : pieces) if (p.box().intersection(box) != null) return false;
		for (AddedPiece a : added) if (a.bounds().intersection(box) != null) return false;
		return true;
	}

	public AddedPiece addPiece(Blueprint blueprint, Rot rotation, int x, int y, int z) {
		return addPiece(blueprint, null, rotation, x, y, z);
	}

	public AddedPiece addPiece(Blueprint blueprint, Palette palette, Rot rotation, int x, int y, int z) {
		if (!registered.test(blueprint.id())) {
			throw new IllegalArgumentException("Blueprint " + blueprint.id() + " is not registered; added pieces must be (they are saved by id)");
		}
		long pieceSeed = SkRandom.hash(seed, x, y, z, 0xADD + added.size());
		BakedBlueprint baked = blueprint.bake(pieceSeed, palette, rotation, Mirror.NONE);
		Box b = BlueprintPlacer.affectedBox(baked, x, y, z);
		if (!reach.contains(b)) {
			throw new IllegalArgumentException("Piece " + blueprint.id() + " at " + x + "," + y + "," + z + " (" + b + ") leaves the structure's reach " + reach);
		}
		AddedPiece p = new AddedPiece(blueprint, baked, x, y, z, b);
		added.add(p);
		return p;
	}

	public List<AddedPiece> addedPieces() { return Collections.unmodifiableList(added); }
}
