package dev.goshi.structurekit.api.mc;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.internal.mc.StateConverter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public final class McBridge {
	private McBridge() {
	}

	public static BlockDef of(Block block) {
		return BlockDef.of(BuiltInRegistries.BLOCK.getKey(block).toString());
	}

	public static BlockDef of(BlockState state) {
		BlockDef d = of(state.getBlock());
		BlockState defaults = state.getBlock().defaultBlockState();
		for (Property<?> p : state.getProperties()) d = addIfChanged(d, state, defaults, p);
		return d;
	}

	private static <T extends Comparable<T>> BlockDef addIfChanged(BlockDef d, BlockState s, BlockState defaults, Property<T> p) {
		T v = s.getValue(p);
		return v.equals(defaults.getValue(p)) ? d : d.with(p.getName(), p.getName(v));
	}

	public static BlockState toState(BlockDef def) {
		return StateConverter.toState(def);
	}
}
