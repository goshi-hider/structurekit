package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.EntitySpec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.List;

final class ProcessingBlockWorld implements BlockWorld {
	private record PendingBe(BlockPos pos, Block expected, BlockEntityData data, long seed) {}
	private record PendingEntity(EntitySpec spec, double x, double y, double z, float yaw, dev.goshi.structurekit.api.blueprint.Rot rot, dev.goshi.structurekit.api.blueprint.Mirror mirror) {}

	private final McBlockWorld out;
	private final BlockPos origin;
	private final List<StructureTemplate.StructureBlockInfo> infos = new ArrayList<>();
	private final List<PendingBe> blockEntities = new ArrayList<>();
	private final List<PendingEntity> entities = new ArrayList<>();
	private Block lastBlock;

	ProcessingBlockWorld(McBlockWorld out, BlockPos origin) {
		this.out = out;
		this.origin = origin;
	}

	@Override public int minY() { return out.minY(); }
	@Override public int maxYExclusive() { return out.maxYExclusive(); }
	@Override public boolean isAir(int x, int y, int z) { return out.isAir(x, y, z); }
	@Override public boolean isLiquid(int x, int y, int z) { return out.isLiquid(x, y, z); }
	@Override public boolean isSolidGround(int x, int y, int z) { return out.isSolidGround(x, y, z); }

	@Override
	public void setBlock(int x, int y, int z, BlockDef def, boolean waterlog) {
		var state = McBlockWorld.stateOf(def, waterlog);
		lastBlock = state.getBlock();
		infos.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x - origin.getX(), y - origin.getY(), z - origin.getZ()), state, null));
	}

	@Override
	public void setBlockEntity(int x, int y, int z, BlockEntityData data, long lootSeed) {
		blockEntities.add(new PendingBe(new BlockPos(x, y, z), lastBlock, data, lootSeed));
	}

	@Override
	public void addEntity(EntitySpec spec, double x, double y, double z, float yaw) {
		entities.add(new PendingEntity(spec, x, y, z, yaw, dev.goshi.structurekit.api.blueprint.Rot.NONE, dev.goshi.structurekit.api.blueprint.Mirror.NONE));
	}

	@Override
	public void addEntity(EntitySpec spec, double x, double y, double z, float yaw, dev.goshi.structurekit.api.blueprint.Rot rot, dev.goshi.structurekit.api.blueprint.Mirror mirror) {
		entities.add(new PendingEntity(spec, x, y, z, yaw, rot, mirror));
	}

	void flush(StructurePlaceSettings settings) {
		List<StructureTemplate.StructureBlockInfo> processed =
				StructureTemplate.processBlockInfos(out.level(), origin, origin, settings, infos);
		for (StructureTemplate.StructureBlockInfo info : processed) out.setState(info.pos(), info.state());
		for (PendingBe be : blockEntities) {
			if (out.level().getBlockState(be.pos()).is(be.expected())) {
				out.setBlockEntity(be.pos().getX(), be.pos().getY(), be.pos().getZ(), be.data(), be.seed());
			}
		}
		for (PendingEntity e : entities) out.addEntity(e.spec(), e.x(), e.y(), e.z(), e.yaw(), e.rot(), e.mirror());
	}
}
