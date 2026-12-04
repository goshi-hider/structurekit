package dev.goshi.structurekit.internal.inject;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Facing;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.inject.JigsawSpec;

import java.util.ArrayList;
import java.util.List;

public final class JigsawLayout {
	public record Placed(int x, int y, int z, Facing front, Facing top, JigsawSpec spec) {}

	private JigsawLayout() {
	}

	public static int sizeX(ElementSpec spec, Rot rot) { return rot.swapsAxes() ? spec.sizeZ() : spec.sizeX(); }

	public static int sizeZ(ElementSpec spec, Rot rot) { return rot.swapsAxes() ? spec.sizeX() : spec.sizeZ(); }

	public static List<Placed> layout(ElementSpec spec, Rot rot) {
		List<Placed> out = new ArrayList<>(spec.jigsaws().size());
		for (JigsawSpec j : spec.jigsaws()) {
			int[] c = Blueprint.transformCell(spec.sizeX(), spec.sizeZ(), j.x(), j.y(), j.z(), rot, Mirror.NONE);
			out.add(new Placed(c[0], c[1], c[2], j.facing().rotate(rot), j.top().rotate(rot), j));
		}
		return out;
	}

	public static int[] connectorCell(dev.goshi.structurekit.api.blueprint.Connector c) {
		boolean alongX = c.facing().axis() == Facing.Axis.Z;
		int off = (c.width() - 1) / 2;
		return new int[]{c.x() + (alongX ? off : 0), c.y(), c.z() + (alongX ? 0 : off)};
	}

	public static String boundaryProblem(JigsawSpec j, int sx, int sy, int sz) {
		if (j.x() < 0 || j.y() < 0 || j.z() < 0 || j.x() >= sx || j.y() >= sy || j.z() >= sz) {
			return "is outside the blueprint (" + sx + "x" + sy + "x" + sz + ")";
		}
		boolean ok = switch (j.facing()) {
			case NORTH -> j.z() == 0;
			case SOUTH -> j.z() == sz - 1;
			case WEST -> j.x() == 0;
			case EAST -> j.x() == sx - 1;
			case DOWN -> j.y() == 0;
			case UP -> j.y() == sy - 1;
		};
		return ok ? null : "faces " + j.facing().getName() + " but is not on the blueprint's " + j.facing().getName() + " face";
	}
}
