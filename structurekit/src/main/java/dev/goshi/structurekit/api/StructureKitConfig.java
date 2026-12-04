package dev.goshi.structurekit.api;

public record StructureKitConfig(boolean disableInjections, boolean debugLogging, int retryBudget, boolean enableExport) {
	public static final int MIN_RETRY_BUDGET = 1;
	public static final int MAX_RETRY_BUDGET = 1000;
	public static final int DEFAULT_RETRY_BUDGET = 32;

	public static final StructureKitConfig DEFAULTS = new StructureKitConfig(false, false, DEFAULT_RETRY_BUDGET, false);

	public StructureKitConfig {
		retryBudget = Math.max(MIN_RETRY_BUDGET, Math.min(MAX_RETRY_BUDGET, retryBudget));
	}

	public StructureKitConfig(boolean disableInjections, boolean debugLogging, int retryBudget) {
		this(disableInjections, debugLogging, retryBudget, false);
	}
}
