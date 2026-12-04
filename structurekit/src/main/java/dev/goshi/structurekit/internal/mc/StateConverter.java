package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.internal.SkLog;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class StateConverter {
	private static final Map<BlockDef, BlockState> CACHE = new ConcurrentHashMap<>();
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private StateConverter() {
	}

	public static BlockState toState(BlockDef def) {
		BlockState cached = CACHE.get(def);
		if (cached != null) return cached;
		BlockState made = convert(def);
		CACHE.put(def, made);
		return made;
	}

	public static BlockState waterlogged(BlockState state) {
		return state.hasProperty(BlockStateProperties.WATERLOGGED) ? state.setValue(BlockStateProperties.WATERLOGGED, true) : state;
	}

	private static BlockState convert(BlockDef def) {
		int colon = def.id().indexOf(':');
		Identifier id = Identifier.fromNamespaceAndPath(def.id().substring(0, colon), def.id().substring(colon + 1));
		if (!BuiltInRegistries.BLOCK.containsKey(id)) {
			warnOnce("block:" + def.id(), "Unknown block '{}' in a blueprint; placing air instead.", def.id());
			return Blocks.AIR.defaultBlockState();
		}
		BlockState state = BuiltInRegistries.BLOCK.getValue(id).defaultBlockState();
		for (Map.Entry<String, String> e : def.properties().entrySet()) {
			Property<?> p = state.getBlock().getStateDefinition().getProperty(e.getKey());
			if (p == null) {
				if (e.getKey().equals("axis")) continue;
				warnOnce("prop:" + def.id() + "#" + e.getKey(), "Block '{}' has no property '{}'; ignoring it.", def.id(), e.getKey());
				continue;
			}
			BlockState next = withValue(state, p, e.getValue());
			if (next == state && !p.getValue(e.getValue()).isPresent()) {
				warnOnce("val:" + def.id() + "#" + e.getKey() + "=" + e.getValue(), "Block '{}' property '{}' has no value '{}'; ignoring it.", def.id(), e.getKey(), e.getValue());
			}
			state = next;
		}
		return state;
	}

	private static <T extends Comparable<T>> BlockState withValue(BlockState state, Property<T> p, String value) {
		return p.getValue(value).map(v -> state.setValue(p, v)).orElse(state);
	}

	private static void warnOnce(String key, String message, Object... args) {
		if (WARNED.add(key)) SkLog.warn(message, args);
	}
}
