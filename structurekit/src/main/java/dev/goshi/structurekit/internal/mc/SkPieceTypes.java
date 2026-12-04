package dev.goshi.structurekit.internal.mc;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;

public final class SkPieceTypes {
	public static final Identifier BLUEPRINT_ID = Identifier.fromNamespaceAndPath("structurekit", "blueprint");
	public static final Identifier BLUEPRINT_ELEMENT_ID = Identifier.fromNamespaceAndPath("structurekit", "blueprint");

	private static StructurePieceType blueprint;
	private static StructurePoolElementType<BlueprintPoolElement> blueprintElement;
	private static StructureType<KitStructure> kitStructure;

	public static final Identifier KIT_STRUCTURE_ID = Identifier.fromNamespaceAndPath("structurekit", "kit");

	private SkPieceTypes() {
	}

	public static void register() {
		blueprint = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, BLUEPRINT_ID,
				(StructurePieceType) (context, tag) -> BlueprintPiece.load(tag));
		blueprintElement = Registry.register(BuiltInRegistries.STRUCTURE_POOL_ELEMENT, BLUEPRINT_ELEMENT_ID,
				(StructurePoolElementType<BlueprintPoolElement>) () -> BlueprintPoolElement.CODEC);
		kitStructure = Registry.register(BuiltInRegistries.STRUCTURE_TYPE, KIT_STRUCTURE_ID,
				(StructureType<KitStructure>) () -> KitStructure.CODEC);
	}

	public static StructureType<KitStructure> kitStructure() {
		if (kitStructure == null) throw new IllegalStateException("StructureKit structure types are not registered yet");
		return kitStructure;
	}

	public static StructurePieceType blueprint() {
		if (blueprint == null) throw new IllegalStateException("StructureKit piece types are not registered yet");
		return blueprint;
	}

	public static StructurePoolElementType<BlueprintPoolElement> blueprintElement() {
		if (blueprintElement == null) throw new IllegalStateException("StructureKit pool element types are not registered yet");
		return blueprintElement;
	}
}
