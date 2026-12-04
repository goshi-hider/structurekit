package dev.goshi.structurekit.internal.attach;

import dev.goshi.structurekit.api.attach.Attachment;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.function.Predicate;

public final class AttachmentRegistry {
	private static final AttachmentRegistry GLOBAL = new AttachmentRegistry();

	public static final Comparator<Attachment> ORDER = Comparator.comparingInt(Attachment::priority).thenComparing(a -> a.id().toString());

	private final ConcurrentSkipListMap<String, Attachment> byId = new ConcurrentSkipListMap<>();
	private volatile boolean frozen;

	public static AttachmentRegistry global() { return GLOBAL; }

	public synchronized void add(Attachment a) {
		if (frozen) throw new IllegalStateException("registries are frozen (register attachments during mod initialisation)");
		if (byId.putIfAbsent(a.id().toString(), a) != null) throw new IllegalStateException("an attachment with id " + a.id() + " is already registered");
	}

	public Optional<Attachment> find(Identifier id) { return Optional.ofNullable(byId.get(id.toString())); }

	public List<Attachment> all() {
		List<Attachment> l = new ArrayList<>(byId.values());
		l.sort(ORDER);
		return l;
	}

	public boolean isEmpty() { return byId.isEmpty(); }

	public List<Attachment> forStructure(Identifier structure, Predicate<Identifier> inTag) {
		List<Attachment> out = new ArrayList<>();
		for (Attachment a : byId.values()) {
			boolean hit = a.structures().contains(structure);
			for (int i = 0; !hit && i < a.structureTags().size(); i++) hit = inTag.test(a.structureTags().get(i));
			if (hit) out.add(a);
		}
		out.sort(ORDER);
		return out;
	}

	public synchronized void freeze() { frozen = true; }
}
