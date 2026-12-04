package dev.goshi.structurekit.api.preset;

import dev.goshi.structurekit.api.blueprint.Blueprint;
import dev.goshi.structurekit.api.blueprint.Mirror;
import dev.goshi.structurekit.api.blueprint.Rot;
import dev.goshi.structurekit.api.room.Room;
import dev.goshi.structurekit.api.room.RoomLayout;
import dev.goshi.structurekit.api.room.Theme;
import dev.goshi.structurekit.internal.room.RoomGenerator;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class PresetTest {
	static Identifier id(String p) { return Identifier.fromNamespaceAndPath("test", p); }

	static List<Blueprint> blueprints(Theme t) {
		List<Blueprint> out = new ArrayList<>();
		for (Room r : t.starts()) out.add(r.blueprint());
		for (Room r : t.rooms()) if (!out.contains(r.blueprint())) out.add(r.blueprint());
		out.addAll(t.caps());
		return out;
	}

	static void check(Function<Identifier, Theme> preset, String name, int seeds, int maxFallbacks) {
		Theme t = preset.apply(id(name));
		for (Blueprint bp : blueprints(t)) {
			assertTrue(bp.id().getPath().startsWith(name + "/"), bp.id().toString());
			for (Rot r : Rot.values()) assertTrue(bp.bake(7, null, r, Mirror.NONE).writtenCells() > 0, bp.id() + " " + r);
		}
		int fallbacks = 0;
		for (long seed = 0; seed < seeds; seed++) {
			RoomLayout l = RoomGenerator.generate(t, seed * 0x9E3779B97F4A7C15L, 32);
			assertEquals(l.describe(), RoomGenerator.generate(t, seed * 0x9E3779B97F4A7C15L, 32).describe());
			if (l.fallback()) {
				fallbacks++;
				continue;
			}
			assertTrue(l.roomCount() >= t.minRooms() && l.roomCount() <= t.maxRooms());
			for (Theme.TagRule rule : t.rules()) assertTrue(rule.count().contains(l.countTag(rule.tag())), () -> name + " " + rule);
			for (int i = 0; i < l.rooms().size(); i++) {
				for (int j = i + 1; j < l.rooms().size(); j++) assertNull(l.rooms().get(i).box().intersection(l.rooms().get(j).box()));
			}
		}
		assertTrue(fallbacks <= maxFallbacks, name + " fallbacks: " + fallbacks + " of " + seeds);
	}

	@Test
	void dungeonSmall() {
		check(DungeonSmall::theme, "crypt", 200, 6);
	}

	@Test
	void strongholdLike() {
		check(StrongholdLike::theme, "keep", 100, 5);
	}

	@Test
	void bastionLike() {
		check(BastionLike::theme, "citadel", 100, 5);
	}

	@Test
	void presetsAcceptOtherPalettes() {
		Theme t = DungeonSmall.theme(id("snowy_crypt"), dev.goshi.structurekit.api.blueprint.Palettes.VILLAGE_SNOWY);
		assertEquals(dev.goshi.structurekit.api.blueprint.Palettes.VILLAGE_SNOWY, t.palette());
	}
}
