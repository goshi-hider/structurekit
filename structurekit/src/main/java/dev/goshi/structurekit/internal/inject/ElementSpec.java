package dev.goshi.structurekit.internal.inject;

import dev.goshi.structurekit.api.inject.JigsawSpec;
import dev.goshi.structurekit.api.inject.ProcessorChoice;
import dev.goshi.structurekit.api.inject.Projection;
import net.minecraft.resources.Identifier;

import java.util.List;

public record ElementSpec(Identifier blueprintId, Identifier paletteId, int sizeX, int sizeY, int sizeZ,
						  List<JigsawSpec> jigsaws, ProcessorChoice processors, Projection projection) {
	public ElementSpec {
		jigsaws = List.copyOf(jigsaws);
	}

	public String describe() {
		return blueprintId + (paletteId != null ? " palette=" + paletteId : "") + " attach=" + jigsaws.get(0).name()
				+ "@" + jigsaws.get(0).x() + "," + jigsaws.get(0).y() + "," + jigsaws.get(0).z() + " " + jigsaws.get(0).facing().getName()
				+ (jigsaws.size() > 1 ? " +" + (jigsaws.size() - 1) + " jigsaw(s)" : "")
				+ " processors=" + (processors.mode() == ProcessorChoice.Mode.EXPLICIT ? processors.id() : processors.mode().name().toLowerCase(java.util.Locale.ROOT))
				+ " projection=" + projection.name().toLowerCase(java.util.Locale.ROOT);
	}
}
