package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.internal.piece.DataSink;
import dev.goshi.structurekit.internal.piece.DataSource;
import net.minecraft.nbt.CompoundTag;

public final class TagData implements DataSink, DataSource {
	private final CompoundTag tag;

	public TagData(CompoundTag tag) {
		this.tag = tag;
	}

	@Override public void putString(String key, String value) { tag.putString(key, value); }
	@Override public void putInt(String key, int value) { tag.putInt(key, value); }
	@Override public void putLong(String key, long value) { tag.putLong(key, value); }

	@Override public boolean has(String key) { return tag.contains(key); }
	@Override public String getString(String key) { return tag.getStringOr(key, ""); }
	@Override public int getInt(String key) { return tag.getIntOr(key, 0); }
	@Override public long getLong(String key) { return tag.getLongOr(key, 0L); }
}
