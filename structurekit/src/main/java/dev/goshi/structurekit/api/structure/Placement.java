package dev.goshi.structurekit.api.structure;

import net.minecraft.resources.Identifier;

import java.util.List;

public final class Placement {
	public enum Kind {
		RANDOM_SPREAD,
		CONCENTRIC_RINGS
	}

	private final Kind kind;
	private final int spacing, separation, distance, spread, count;
	private final boolean triangular;
	private final Integer salt;
	private final float frequency;
	private final List<Identifier> preferredBiomeTags;

	private Placement(Kind kind, int spacing, int separation, boolean triangular, int distance, int spread, int count,
					  Integer salt, float frequency, List<Identifier> preferredBiomeTags) {
		this.kind = kind;
		this.spacing = spacing;
		this.separation = separation;
		this.triangular = triangular;
		this.distance = distance;
		this.spread = spread;
		this.count = count;
		this.salt = salt;
		this.frequency = frequency;
		this.preferredBiomeTags = List.copyOf(preferredBiomeTags);
	}

	public static Placement randomSpread(int spacing, int separation) {
		return new Placement(Kind.RANDOM_SPREAD, spacing, separation, false, 0, 0, 0, null, 1f, List.of());
	}

	public static Placement concentricRings(int distance, int spread, int count) {
		return new Placement(Kind.CONCENTRIC_RINGS, 0, 0, false, distance, spread, count, null, 1f, List.of());
	}

	public Placement salt(int salt) {
		return new Placement(kind, spacing, separation, triangular, distance, spread, count, salt, frequency, preferredBiomeTags);
	}

	public Placement frequency(float frequency) {
		return new Placement(kind, spacing, separation, triangular, distance, spread, count, salt, frequency, preferredBiomeTags);
	}

	public Placement triangular() {
		return new Placement(kind, spacing, separation, true, distance, spread, count, salt, frequency, preferredBiomeTags);
	}

	public Placement preferredBiomeTags(Identifier... tags) {
		return new Placement(kind, spacing, separation, triangular, distance, spread, count, salt, frequency, List.of(tags));
	}

	public Kind kind() { return kind; }
	public int spacing() { return spacing; }
	public int separation() { return separation; }
	public boolean isTriangular() { return triangular; }
	public int distance() { return distance; }
	public int spread() { return spread; }
	public int count() { return count; }
	public Integer salt() { return salt; }
	public float frequency() { return frequency; }
	public List<Identifier> preferredBiomeTags() { return preferredBiomeTags; }

	String problem() {
		if (!(frequency > 0f && frequency <= 1f)) return "frequency must be within (0, 1], got " + frequency;
		return switch (kind) {
			case RANDOM_SPREAD -> {
				if (spacing < 1 || spacing > 4096) yield "spacing must be 1..4096, got " + spacing;
				if (separation < 0) yield "separation must not be negative, got " + separation;
				if (separation >= spacing) yield "separation (" + separation + ") must be smaller than spacing (" + spacing + ")";
				if (!preferredBiomeTags.isEmpty()) yield "preferredBiomeTags only applies to concentric rings";
				yield null;
			}
			case CONCENTRIC_RINGS -> {
				if (distance < 0 || distance > 1023) yield "distance must be 0..1023, got " + distance;
				if (spread < 0 || spread > 1023) yield "spread must be 0..1023, got " + spread;
				if (count < 1 || count > 4095) yield "count must be 1..4095, got " + count;
				if (triangular) yield "triangular only applies to random spread";
				yield null;
			}
		};
	}

	@Override
	public String toString() {
		return switch (kind) {
			case RANDOM_SPREAD -> "randomSpread(spacing " + spacing + ", separation " + separation + (triangular ? ", triangular" : "")
					+ ", frequency " + frequency + (salt != null ? ", salt " + salt : "") + ")";
			case CONCENTRIC_RINGS -> "concentricRings(distance " + distance + ", spread " + spread + ", count " + count + ")";
		};
	}
}
