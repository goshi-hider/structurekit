package dev.goshi.structurekit.internal.mc;

import com.mojang.datafixers.util.Either;
import dev.goshi.structurekit.api.structure.BiomeContext;
import dev.goshi.structurekit.internal.SkLog;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

final class LazyBiomeSet extends HolderSet.ListBacked<Biome> {
	private final Registry<Biome> registry;
	private final List<Identifier> tags, ids;
	private final Predicate<BiomeContext> filter;
	private final String owner;
	private volatile List<Holder<Biome>> contents;
	private volatile Set<ResourceKey<Biome>> keys;

	LazyBiomeSet(Registry<Biome> registry, List<Identifier> tags, List<Identifier> ids, Predicate<BiomeContext> filter, String owner) {
		this.registry = registry;
		this.tags = List.copyOf(tags);
		this.ids = List.copyOf(ids);
		this.filter = filter;
		this.owner = owner;
	}

	@Override
	protected List<Holder<Biome>> contents() {
		List<Holder<Biome>> c = contents;
		if (c == null) {
			synchronized (this) {
				c = contents;
				if (c == null) c = resolve();
			}
		}
		return c;
	}

	private List<Holder<Biome>> resolve() {
		LinkedHashSet<Holder<Biome>> set = new LinkedHashSet<>();
		if (tags.isEmpty() && ids.isEmpty()) {
			registry.listElements().forEach(set::add);
		}
		for (Identifier t : tags) {
			Optional<HolderSet.Named<Biome>> named = registry.get(TagKey.create(Registries.BIOME, t));
			if (named.isEmpty()) {
				SkLog.warn("Structure {}: biome tag #{} does not exist; ignored", owner, t);
				continue;
			}
			named.get().forEach(set::add);
		}
		for (Identifier i : ids) {
			Optional<Holder.Reference<Biome>> ref = registry.get(ResourceKey.create(Registries.BIOME, i));
			if (ref.isEmpty()) {
				SkLog.warn("Structure {}: biome {} does not exist; ignored", owner, i);
				continue;
			}
			set.add(ref.get());
		}
		List<Holder<Biome>> out = new ArrayList<>();
		for (Holder<Biome> h : set) {
			if (filter == null || accept(h)) out.add(h);
		}
		Set<ResourceKey<Biome>> k = new HashSet<>();
		for (Holder<Biome> h : out) h.unwrapKey().ifPresent(k::add);
		if (out.isEmpty()) SkLog.warn("Structure {}: no biome matches its biome rules; it will never generate", owner);
		keys = k;
		contents = List.copyOf(out);
		return contents;
	}

	private boolean accept(Holder<Biome> h) {
		Identifier id = h.unwrapKey().map(ResourceKey::identifier).orElse(null);
		if (id == null) return false;
		try {
			return filter.test(new BiomeContext() {
				@Override public Identifier id() { return id; }
				@Override public boolean hasTag(Identifier tag) { return h.is(TagKey.create(Registries.BIOME, tag)); }
			});
		} catch (RuntimeException e) {
			SkLog.error("Structure " + owner + ": biome filter threw for " + id + "; biome excluded", e);
			return false;
		}
	}

	@Override
	public boolean isBound() {
		return true;
	}

	@Override
	public Either<TagKey<Biome>, List<Holder<Biome>>> unwrap() {
		return Either.right(contents());
	}

	@Override
	public boolean contains(Holder<Biome> holder) {
		contents();
		return holder.unwrapKey().map(keys::contains).orElse(false);
	}

	@Override
	public Optional<TagKey<Biome>> unwrapKey() {
		return Optional.empty();
	}

	@Override
	public String toString() {
		return "StructureKitBiomes[" + owner + "]";
	}
}
