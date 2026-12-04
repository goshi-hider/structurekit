package dev.goshi.structurekit.internal.piece;

import dev.goshi.structurekit.api.blueprint.BakedBlueprint;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.BlueprintException;
import dev.goshi.structurekit.api.blueprint.BlueprintPlacer;
import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.internal.BlueprintRegistry;

import java.util.ArrayList;
import java.util.List;

public final class PieceResolver {
	public sealed interface Resolution permits Resolved, Unresolved {}

	public record Resolved(BakedBlueprint baked, List<String> warnings) implements Resolution {}

	public record Unresolved(String reason) implements Resolution {}

	private PieceResolver() {
	}

	public static Resolution resolve(PieceData data, BlueprintRegistry registry) {
		Blueprint bp = registry.find(data.blueprintId()).orElse(null);
		if (bp == null) {
			return new Unresolved("blueprint " + data.blueprintId() + " is not registered (was the mod that provides it removed?)");
		}
		List<String> warnings = new ArrayList<>();
		Palette palette = null;
		if (data.paletteId() != null) {
			palette = Palette.byId(data.paletteId());
			if (palette == null) warnings.add("palette " + data.paletteId() + " is not registered; using the default palette of " + bp.id());
		}
		BakedBlueprint baked;
		try {
			baked = bp.bake(data.seed(), palette, data.rot(), data.mirror());
		} catch (BlueprintException e) {
			return new Unresolved("blueprint " + data.blueprintId() + " failed to build: " + e.getMessage());
		}
		boolean sizeKnown = data.sizeX() > 0;
		if (sizeKnown && (baked.sizeX() != data.sizeX() || baked.sizeY() != data.sizeY() || baked.sizeZ() != data.sizeZ())) {
			warnings.add("blueprint " + bp.id() + " changed size since this piece was saved (" + data.sizeX() + "x" + data.sizeY() + "x" + data.sizeZ()
					+ " -> " + baked.sizeX() + "x" + baked.sizeY() + "x" + baked.sizeZ() + "); placement is clipped to the saved bounds");
		}
		return new Resolved(baked, List.copyOf(warnings));
	}

	public static void place(BlockWorld world, PieceData data, Resolved resolved, Box chunkBox) {
		Box clip = chunkBox.intersection(data.bounds());
		if (clip == null) return;
		BlueprintPlacer.place(world, resolved.baked(), data.x(), data.y(), data.z(), clip);
	}
}
