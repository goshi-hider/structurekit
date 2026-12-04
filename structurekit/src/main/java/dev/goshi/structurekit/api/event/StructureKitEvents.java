package dev.goshi.structurekit.api.event;

import dev.goshi.structurekit.internal.SkLog;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class StructureKitEvents {
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	public static final Event<PiecePlaced> PIECE_PLACED = EventFactory.createArrayBacked(PiecePlaced.class, ls -> ctx -> {
		for (PiecePlaced l : ls) {
			try {
				l.onPiecePlaced(ctx);
			} catch (RuntimeException e) {
				failed("PIECE_PLACED", l, e);
			}
		}
	});

	public static final Event<StructureGenerated> STRUCTURE_GENERATED = EventFactory.createArrayBacked(StructureGenerated.class, ls -> ctx -> {
		for (StructureGenerated l : ls) {
			try {
				l.onStructureGenerated(ctx);
			} catch (RuntimeException e) {
				failed("STRUCTURE_GENERATED", l, e);
			}
		}
	});

	public static final Event<RoomSelected> ROOM_SELECTED = EventFactory.createArrayBacked(RoomSelected.class, ls -> sel -> {
		for (RoomSelected l : ls) {
			try {
				if (!l.allow(sel)) return false;
			} catch (RuntimeException e) {
				failed("ROOM_SELECTED", l, e);
			}
		}
		return true;
	});

	private StructureKitEvents() {
	}

	private static void failed(String event, Object listener, RuntimeException e) {
		if (WARNED.add(event + ":" + listener.getClass().getName())) {
			SkLog.error("A " + event + " listener (" + listener.getClass().getName() + ") threw; skipped (logged once per listener)", e);
		}
	}
}
