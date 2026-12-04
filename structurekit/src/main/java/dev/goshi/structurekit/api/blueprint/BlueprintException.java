package dev.goshi.structurekit.api.blueprint;

public class BlueprintException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public BlueprintException(String message) {
		super(message);
	}

	public BlueprintException(String message, Throwable cause) {
		super(message, cause);
	}
}
