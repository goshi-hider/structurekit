package dev.goshi.structurekit.internal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.goshi.structurekit.api.StructureKitConfig;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static volatile StructureKitConfig current = StructureKitConfig.DEFAULTS;

	private ConfigManager() {
	}

	public static StructureKitConfig current() {
		return current;
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("structurekit.json");
	}

	public static void load() {
		Path path = file();
		if (!Files.exists(path)) {
			current = StructureKitConfig.DEFAULTS;
			write(path, current);
			return;
		}
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			JsonElement root = JsonParser.parseReader(reader);
			if (!root.isJsonObject()) {
				throw new IllegalStateException("top-level value must be a JSON object");
			}
			JsonObject json = root.getAsJsonObject();
			StructureKitConfig d = StructureKitConfig.DEFAULTS;
			current = new StructureKitConfig(
					bool(json, "disableInjections", d.disableInjections()),
					bool(json, "debugLogging", d.debugLogging()),
					integer(json, "retryBudget", d.retryBudget()),
					bool(json, "enableExport", d.enableExport()));
		} catch (Exception e) {
			SkLog.warn("Could not read {} ({}); using default settings. The file was left untouched.", path, e.toString());
			current = StructureKitConfig.DEFAULTS;
		}
	}

	private static boolean bool(JsonObject json, String key, boolean fallback) {
		JsonElement e = json.get(key);
		if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean()) {
			return e.getAsBoolean();
		}
		return fallback;
	}

	private static int integer(JsonObject json, String key, int fallback) {
		JsonElement e = json.get(key);
		if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
			return e.getAsInt();
		}
		return fallback;
	}

	private static void write(Path path, StructureKitConfig config) {
		JsonObject json = new JsonObject();
		json.addProperty("disableInjections", config.disableInjections());
		json.addProperty("debugLogging", config.debugLogging());
		json.addProperty("retryBudget", config.retryBudget());
		json.addProperty("enableExport", config.enableExport());
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(json, writer);
			}
		} catch (IOException e) {
			SkLog.warn("Could not write default config to {}: {}", path, e.toString());
		}
	}
}
