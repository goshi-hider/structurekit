package dev.goshi.structurekit.internal.piece;

public interface DataSource {
	boolean has(String key);
	String getString(String key);
	int getInt(String key);
	long getLong(String key);
}
