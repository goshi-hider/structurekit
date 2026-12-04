package dev.goshi.structurekit.api.attach;

import net.minecraft.resources.Identifier;

import java.util.List;

public final class VanillaStructures {
	private VanillaStructures() {
	}

	public static final Identifier STRONGHOLD = mc("stronghold");
	public static final Identifier MINESHAFT = mc("mineshaft");
	public static final Identifier MINESHAFT_MESA = mc("mineshaft_mesa");
	public static final Identifier FORTRESS = mc("fortress");
	public static final Identifier MONUMENT = mc("monument");
	public static final Identifier MANSION = mc("mansion");
	public static final Identifier END_CITY = mc("end_city");
	public static final Identifier DESERT_PYRAMID = mc("desert_pyramid");
	public static final Identifier JUNGLE_PYRAMID = mc("jungle_pyramid");
	public static final Identifier IGLOO = mc("igloo");
	public static final Identifier SWAMP_HUT = mc("swamp_hut");
	public static final Identifier SHIPWRECK = mc("shipwreck");
	public static final Identifier SHIPWRECK_BEACHED = mc("shipwreck_beached");
	public static final Identifier OCEAN_RUIN_COLD = mc("ocean_ruin_cold");
	public static final Identifier OCEAN_RUIN_WARM = mc("ocean_ruin_warm");
	public static final Identifier BURIED_TREASURE = mc("buried_treasure");
	public static final Identifier NETHER_FOSSIL = mc("nether_fossil");
	public static final Identifier RUINED_PORTAL = mc("ruined_portal");
	public static final Identifier RUINED_PORTAL_DESERT = mc("ruined_portal_desert");
	public static final Identifier RUINED_PORTAL_JUNGLE = mc("ruined_portal_jungle");
	public static final Identifier RUINED_PORTAL_MOUNTAIN = mc("ruined_portal_mountain");
	public static final Identifier RUINED_PORTAL_NETHER = mc("ruined_portal_nether");
	public static final Identifier RUINED_PORTAL_OCEAN = mc("ruined_portal_ocean");
	public static final Identifier RUINED_PORTAL_SWAMP = mc("ruined_portal_swamp");

	public static List<Identifier> mineshafts() {
		return List.of(MINESHAFT, MINESHAFT_MESA);
	}

	public static List<Identifier> ruinedPortals() {
		return List.of(RUINED_PORTAL, RUINED_PORTAL_DESERT, RUINED_PORTAL_JUNGLE, RUINED_PORTAL_MOUNTAIN, RUINED_PORTAL_NETHER,
				RUINED_PORTAL_OCEAN, RUINED_PORTAL_SWAMP);
	}

	private static Identifier mc(String path) {
		return Identifier.withDefaultNamespace(path);
	}
}
