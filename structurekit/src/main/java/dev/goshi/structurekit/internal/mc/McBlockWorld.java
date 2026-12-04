package dev.goshi.structurekit.internal.mc;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.BlockEntityData;
import dev.goshi.structurekit.api.blueprint.BlockWorld;
import dev.goshi.structurekit.api.blueprint.EntitySpec;
import dev.goshi.structurekit.internal.SkLog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.List;

public final class McBlockWorld implements BlockWorld {
	private final WorldGenLevel level;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

	public McBlockWorld(WorldGenLevel level) {
		this.level = level;
	}

	public WorldGenLevel level() { return level; }

	public static BlockState stateOf(BlockDef def, boolean waterlog) {
		BlockState state = StateConverter.toState(def);
		return waterlog ? StateConverter.waterlogged(state) : state;
	}

	public void setState(BlockPos at, BlockState state) {
		level.setBlock(at, state, Block.UPDATE_CLIENTS);
	}

	@Override
	public int minY() { return level.getMinY(); }

	@Override
	public int maxYExclusive() { return level.getMinY() + level.getHeight(); }

	@Override
	public boolean isAir(int x, int y, int z) { return level.getBlockState(pos.set(x, y, z)).isAir(); }

	@Override
	public boolean isLiquid(int x, int y, int z) { return !level.getFluidState(pos.set(x, y, z)).isEmpty(); }

	@Override
	public boolean isSolidGround(int x, int y, int z) {
		BlockState s = level.getBlockState(pos.set(x, y, z));
		return !s.getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
	}

	@Override
	public void setBlock(int x, int y, int z, BlockDef def, boolean waterlog) {
		level.setBlock(pos.set(x, y, z), stateOf(def, waterlog), Block.UPDATE_CLIENTS);
	}

	@Override
	public void setBlockEntity(int x, int y, int z, BlockEntityData data, long lootSeed) {
		BlockEntity be = level.getBlockEntity(pos.set(x, y, z));
		if (be == null) {
			SkLog.warnOnce("nobe:" + level.getBlockState(pos).getBlock(), "Blueprint declares block entity data at {},{},{} but the placed block ({}) has no block entity",
					x, y, z, level.getBlockState(pos).getBlock());
			return;
		}
		switch (data) {
			case BlockEntityData.Loot loot -> {
				if (be instanceof RandomizableContainer container) {
					ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, id(loot.lootTable()));
					container.setLootTable(key, loot.seed() != null ? loot.seed() : lootSeed);
				} else {
					SkLog.warnOnce("noloot:" + be.getType() + loot.lootTable(), "Block at {},{},{} is not a loot container; ignoring loot table {}", x, y, z, loot.lootTable());
				}
			}
			case BlockEntityData.Spawner spawner -> {
				EntityType<?> type = entityType(spawner.entityId());
				if (be instanceof SpawnerBlockEntity sbe && type != null) sbe.setEntityId(type, level.getRandom());
			}
			case BlockEntityData.Sign sign -> {
				if (be instanceof SignBlockEntity sbe) {
					setSignText(sbe, text(sign.front(), sign.glowing()), true);
					if (!sign.back().isEmpty()) setSignText(sbe, text(sign.back(), false), false);
				}
			}
			case BlockEntityData.Nbt nbt -> loadNbt(be, nbt.snbt(), lootSeed);
		}
		be.setChanged();
	}

	private void loadNbt(BlockEntity be, String snbt, long lootSeed) {
		try {
			CompoundTag tag = TagParser.parseCompoundFully(snbt);
			tag.remove("x");
			tag.remove("y");
			tag.remove("z");
			if (be instanceof RandomizableContainer && tag.contains("LootTable") && !tag.contains("LootTableSeed")) tag.putLong("LootTableSeed", lootSeed);
			be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
		} catch (Exception e) {
			SkLog.warnOnce("benbt:" + be.getType(), "Could not load block entity data for {} at {}: {}", be.getType(), be.getBlockPos(), e.toString());
		}
	}

	private static SignText text(List<String> lines, boolean glowing) {
		List<Component> messages = new ArrayList<>(4);
		for (int i = 0; i < 4; i++) messages.add(i < lines.size() ? Component.literal(lines.get(i)) : Component.empty());
		return new SignText(messages, messages, DyeColor.BLACK, glowing);
	}

	private void setSignText(SignBlockEntity be, SignText text, boolean front) {
		HolderLookup.Provider registries = level.registryAccess();
		Tag encoded = SignText.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), text).result().orElse(null);
		if (encoded == null) {
			SkLog.warnOnce("signtext", "Could not encode sign text at {}; sign left blank", be.getBlockPos());
			return;
		}
		CompoundTag tag = be.saveWithoutMetadata(registries);
		tag.put(front ? "front_text" : "back_text", encoded);
		be.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
	}

	@Override
	public void addEntity(EntitySpec spec, double x, double y, double z, float yaw, dev.goshi.structurekit.api.blueprint.Rot rotation,
						  dev.goshi.structurekit.api.blueprint.Mirror mirror) {
		if (spec.nbt() == null) {
			addEntity(spec, x, y, z, yaw);
			return;
		}
		try {
			CompoundTag tag = TagParser.parseCompoundFully(spec.nbt().snbt());
			tag.remove("UUID");
			ListTag pos = new ListTag();
			pos.add(DoubleTag.valueOf(x));
			pos.add(DoubleTag.valueOf(y));
			pos.add(DoubleTag.valueOf(z));
			tag.put("Pos", pos);
			if (tag.contains("block_pos")) tag.store("block_pos", BlockPos.CODEC, new BlockPos(spec.nbt().blockX(), spec.nbt().blockY(), spec.nbt().blockZ()));
			Entity entity = EntityType.create(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag), level.getLevel(),
					new EntitySpawnRequest(EntitySpawnReason.STRUCTURE, false)).orElse(null);
			if (entity == null) {
				SkLog.warnOnce("entnbt:" + spec.typeId(), "Could not create entity '{}' from template data; skipping it", spec.typeId());
				return;
			}
			float f = entity.rotate(switch (rotation) {
				case NONE -> net.minecraft.world.level.block.Rotation.NONE;
				case CW_90 -> net.minecraft.world.level.block.Rotation.CLOCKWISE_90;
				case CW_180 -> net.minecraft.world.level.block.Rotation.CLOCKWISE_180;
				case CCW_90 -> net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90;
			});
			f += entity.mirror(net.minecraft.world.level.block.Mirror.valueOf(mirror.name())) - entity.getYRot();
			entity.snapTo(x, y, z, f, entity.getXRot());
			entity.setYBodyRot(f);
			entity.setYHeadRot(f);
			if (entity instanceof Mob mob) {
				if (spec.persistent()) mob.setPersistenceRequired();
				mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), EntitySpawnReason.STRUCTURE, null);
			}
			level.addFreshEntityWithPassengers(entity);
		} catch (Exception e) {
			SkLog.warnOnce("entnbt:" + spec.typeId(), "Could not spawn entity '{}' from template data: {}", spec.typeId(), e.toString());
		}
	}

	@Override
	public void addEntity(EntitySpec spec, double x, double y, double z, float yaw) {
		EntityType<?> type = entityType(spec.typeId());
		if (type == null) return;
		Entity entity = type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
		if (entity == null) return;
		entity.snapTo(x, y, z, yaw, 0.0F);
		if (entity instanceof Mob mob) {
			if (spec.persistent()) mob.setPersistenceRequired();
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), EntitySpawnReason.STRUCTURE, null);
		}
		level.addFreshEntityWithPassengers(entity);
	}

	private static Identifier id(String s) {
		int c = s.indexOf(':');
		return c < 0 ? Identifier.fromNamespaceAndPath("minecraft", s) : Identifier.fromNamespaceAndPath(s.substring(0, c), s.substring(c + 1));
	}

	private static EntityType<?> entityType(String id) {
		Identifier key = id(id);
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(key)) {
			SkLog.warnOnce("entity:" + id, "Unknown entity type '{}' in a blueprint; skipping it", id);
			return null;
		}
		return BuiltInRegistries.ENTITY_TYPE.getValue(key);
	}
}
