package dev.goshi.structurekit.api.blueprint;

import java.util.ArrayList;
import java.util.List;

public final class ConnectorMatcher {
	public record Orientation(Rot rot, Mirror mirror) {}

	private ConnectorMatcher() {
	}

	public static boolean compatible(Connector a, Connector b) {
		return a.type().compatibleWith(b.type())
				&& a.facing() == b.facing().opposite()
				&& a.width() == b.width() && a.height() == b.height();
	}

	public static int[] alignOrigin(int aox, int aoy, int aoz, Connector a, Connector b) {
		if (!compatible(a, b)) throw new IllegalArgumentException("Connectors " + a.name() + " and " + b.name() + " are not compatible");
		return new int[]{
				aox + a.x() + a.facing().dx() - b.x(),
				aoy + a.y() + a.facing().dy() - b.y(),
				aoz + a.z() + a.facing().dz() - b.z()};
	}

	public static List<Orientation> orientationsFacing(Connector connector, Facing target) {
		List<Orientation> out = new ArrayList<>();
		for (Mirror m : new Mirror[]{Mirror.NONE, Mirror.LEFT_RIGHT}) {
			for (Rot r : Rot.values()) {
				if (connector.facing().mirror(m).rotate(r) == target) out.add(new Orientation(r, m));
			}
		}
		return out;
	}

	public static List<int[]> openingCells(int ox, int oy, int oz, Connector c) {
		boolean alongX = c.facing().axis() == Facing.Axis.Z;
		List<int[]> cells = new ArrayList<>();
		for (int i = 0; i < c.width(); i++)
			for (int j = 0; j < c.height(); j++)
				cells.add(new int[]{ox + c.x() + (alongX ? i : 0), oy + c.y() + j, oz + c.z() + (alongX ? 0 : i)});
		return cells;
	}
}
