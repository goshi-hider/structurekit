package dev.goshi.structurekit.api;

import dev.goshi.structurekit.api.attach.Attachment;
import dev.goshi.structurekit.api.attach.AttachmentBuilder;
import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.inject.Injection;
import dev.goshi.structurekit.api.inject.InjectionBuilder;
import dev.goshi.structurekit.api.room.RoomLayout;
import dev.goshi.structurekit.api.room.Theme;
import dev.goshi.structurekit.api.structure.StructureBuilder;
import dev.goshi.structurekit.api.structure.StructureDefinition;
import dev.goshi.structurekit.internal.room.RoomGenerator;
import dev.goshi.structurekit.internal.room.ThemeRegistry;
import dev.goshi.structurekit.internal.structure.StructureRegistry;
import dev.goshi.structurekit.internal.BlueprintRegistry;
import dev.goshi.structurekit.internal.attach.AttachmentRegistry;
import dev.goshi.structurekit.internal.ConfigManager;
import dev.goshi.structurekit.internal.inject.InjectionRegistry;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;

public final class StructureKit {
	public static final String MOD_ID = "structurekit";

	private StructureKit() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static StructureKitConfig config() {
		return ConfigManager.current();
	}

	public static Blueprint registerBlueprint(Blueprint blueprint) {
		return BlueprintRegistry.register(blueprint);
	}

	public static Optional<Blueprint> blueprint(Identifier id) {
		return BlueprintRegistry.get(id);
	}

	public static List<Blueprint> blueprintsWithTag(String tag) {
		return BlueprintRegistry.global().withTag(tag);
	}

	public static List<String> blueprintIds() {
		return BlueprintRegistry.ids();
	}

	public static InjectionBuilder inject(Identifier id) {
		return new InjectionBuilder(id);
	}

	public static List<Injection> injections() {
		return InjectionRegistry.global().all().stream().map(Injection::of).toList();
	}

	public static StructureBuilder structure(Identifier id) {
		return new StructureBuilder(id);
	}

	public static List<StructureDefinition> structures() {
		return StructureRegistry.global().all();
	}

	public static Theme registerTheme(Theme theme) {
		return ThemeRegistry.global().add(theme);
	}

	public static Optional<Theme> theme(Identifier id) {
		return ThemeRegistry.global().find(id);
	}

	public static RoomLayout generateLayout(Theme theme, long seed) {
		return RoomGenerator.generate(theme, seed, config().retryBudget());
	}

	public static AttachmentBuilder attach(Identifier id) {
		return new AttachmentBuilder(id);
	}

	public static List<Attachment> attachments() {
		return AttachmentRegistry.global().all();
	}
}
