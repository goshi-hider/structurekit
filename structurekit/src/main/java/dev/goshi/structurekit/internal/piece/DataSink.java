package dev.goshi.structurekit.internal.piece;

public interface DataSink {
	void putString(String key, String value);
	void putInt(String key, int value);
	void putLong(String key, long value);
}
