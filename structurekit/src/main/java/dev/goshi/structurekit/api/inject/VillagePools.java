package dev.goshi.structurekit.api.inject;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

public final class VillagePools {
	private VillagePools() {
	}

	public static PoolTarget houses(VillageType type) {
		return new PoolTarget(Pools.mc("village/" + type.path() + "/houses"), Pools.BUILDING_ENTRANCE,
				PoolTarget.DefaultAttach.FIRST_CONNECTOR, type.palette(), Pools.mc("village/" + type.path() + "/villagers"));
	}

	public static PoolTarget zombieHouses(VillageType type) {
		return new PoolTarget(Pools.mc("village/" + type.path() + "/zombie/houses"), Pools.BUILDING_ENTRANCE,
				PoolTarget.DefaultAttach.FIRST_CONNECTOR, type.palette(), Pools.mc("village/" + type.path() + "/zombie/villagers"));
	}

	public static List<PoolTarget> houses(VillageType... types) {
		return houses(Arrays.asList(types));
	}

	public static List<PoolTarget> houses(Collection<VillageType> types) {
		return types.stream().map(VillagePools::houses).toList();
	}

	public static List<PoolTarget> zombieHouses(Collection<VillageType> types) {
		return types.stream().map(VillagePools::zombieHouses).toList();
	}

	public static List<PoolTarget> allHousesIncludingZombie() {
		List<PoolTarget> out = new ArrayList<>(houses(VillageType.ALL));
		out.addAll(zombieHouses(VillageType.ALL));
		return List.copyOf(out);
	}

	public static Identifier housesPoolId(VillageType type) {
		return houses(type).pool();
	}
}
