package dev.goshi.structurekit.api.structure;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Palette;
import dev.goshi.structurekit.api.blueprint.Rot;

import java.util.ArrayList;
import java.util.List;

public final class Arrangement {
	public record Part(Blueprint blueprint, int x, int y, int z, Rot rotation, Palette palette) {}

	private final List<Part> parts;

	private Arrangement(List<Part> parts) {
		this.parts = List.copyOf(parts);
	}

	public static Builder builder() {
		return new Builder();
	}

	public List<Part> parts() { return parts; }

	public static final class Builder {
		private final List<Part> parts = new ArrayList<>();

		private Builder() {
		}

		public Builder add(Blueprint blueprint, int x, int y, int z) {
			return add(blueprint, x, y, z, Rot.NONE, null);
		}

		public Builder add(Blueprint blueprint, int x, int y, int z, Rot rotation) {
			return add(blueprint, x, y, z, rotation, null);
		}

		public Builder add(Blueprint blueprint, int x, int y, int z, Rot rotation, Palette palette) {
			parts.add(new Part(blueprint, x, y, z, rotation == null ? Rot.NONE : rotation, palette));
			return this;
		}

		public Arrangement build() {
			return new Arrangement(parts);
		}
	}
}
