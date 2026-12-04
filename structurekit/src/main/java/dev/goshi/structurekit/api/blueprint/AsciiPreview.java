package dev.goshi.structurekit.api.blueprint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AsciiPreview {
	private static final String SYMBOLS = "#%@&$+=~^*oO0123456789abcdefghijklmnpqrstuvwxyzABCDEFGHIJKLMNPQRSTUVWXYZ";

	private AsciiPreview() {
	}

	public static List<String> render(BakedBlueprint b) {
		Map<BlockDef, Character> legend = new LinkedHashMap<>();
		List<String> out = new ArrayList<>();
		out.add(b.id() + "  size " + b.sizeX() + "x" + b.sizeY() + "x" + b.sizeZ() + "  rot=" + b.rotation()
				+ " mirror=" + b.mirror() + " seed=" + b.seed() + " palette=" + b.palette().id());
		for (int y = 0; y < b.sizeY(); y++) {
			out.add("Layer y=" + y);
			for (int z = 0; z < b.sizeZ(); z++) {
				StringBuilder sb = new StringBuilder();
				for (int x = 0; x < b.sizeX(); x++) {
					BlockDef d = b.blockAt(x, y, z);
					if (d == null) sb.append('-');
					else if (d.isAir()) sb.append('.');
					else sb.append(legend.computeIfAbsent(d, k -> SYMBOLS.charAt(legend.size() % SYMBOLS.length())));
				}
				out.add(sb.toString());
			}
		}
		out.add("Legend:");
		for (Map.Entry<BlockDef, Character> e : legend.entrySet()) out.add("  " + e.getValue() + " = " + e.getKey());
		if (!b.connectors().isEmpty()) {
			out.add("Connectors:");
			for (Connector c : b.connectors()) {
				out.add("  " + c.name() + " [" + c.type().id() + "] at (" + c.x() + "," + c.y() + "," + c.z() + ") facing "
						+ c.facing().getName() + " size " + c.width() + "x" + c.height());
			}
		}
		return out;
	}
}
