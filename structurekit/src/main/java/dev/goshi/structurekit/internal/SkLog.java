package dev.goshi.structurekit.internal;

import dev.goshi.structurekit.api.StructureKit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class SkLog {
	private static final Logger LOGGER = LoggerFactory.getLogger(StructureKit.MOD_ID);

	private SkLog() {
	}

	public static void info(String message, Object... args) {
		LOGGER.info(message, args);
	}

	private static final Set<String> ONCE = ConcurrentHashMap.newKeySet();

	public static void warnOnce(String key, String message, Object... args) {
		if (ONCE.add(key)) warn(message + " (logged once)", args);
	}

	public static void warn(String message, Object... args) {
		LOGGER.warn(message, args);
	}

	public static void error(String message, Throwable error) {
		LOGGER.error(message, error);
	}

	public static void debug(Supplier<String> message) {
		if (StructureKit.config().debugLogging()) {
			LOGGER.info("[debug] {}", message.get());
		}
	}
}
