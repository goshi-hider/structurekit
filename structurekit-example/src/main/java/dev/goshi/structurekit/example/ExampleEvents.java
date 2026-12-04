package dev.goshi.structurekit.example;

import dev.goshi.structurekit.api.blueprint.BlockDef;
import dev.goshi.structurekit.api.blueprint.Box;
import dev.goshi.structurekit.api.event.StructureKitEvents;
import dev.goshi.structurekit.example.blueprints.CozyHouse;
import dev.goshi.structurekit.example.structures.RuinedTower;
import net.minecraft.resources.Identifier;

final class ExampleEvents {
	static final Identifier CRYPT = Identifier.fromNamespaceAndPath(StructureKitExample.MOD_ID, "crypt");

	private ExampleEvents() {
	}

	static void register() {
		StructureKitEvents.ROOM_SELECTED.register(sel ->
				!(sel.themeId().equals(CRYPT) && sel.tags().contains("treasure") && sel.depth() <= 2));

		StructureKitEvents.STRUCTURE_GENERATED.register(ctx -> {
			if (!ctx.structureId().equals(RuinedTower.ID)) return;
			int x = ctx.chunkX() * 16 + 8, z = ctx.chunkZ() * 16 + 8;
			if ((long) x * x + (long) z * z < 256L * 256L) ctx.cancel();
		});

		StructureKitEvents.PIECE_PLACED.register(ctx -> {
			if (!ctx.blueprintId().equals(CozyHouse.ID)) return;
			Box b = ctx.pieceBounds();
			int cx = (b.minX() + b.maxX()) / 2, cz = (b.minZ() + b.maxZ()) / 2, y = ctx.y() + 1;
			if (ctx.chunkBox().contains(cx, y, cz) && ctx.world().isAir(cx, y, cz)) {
				ctx.world().setBlock(cx, y, cz, BlockDef.of("minecraft:red_carpet"), false);
			}
		});
	}
}
