package dev.mas.gametweaks;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Replanting when you have no sapling: we keep the spot "reserved" and, once the leaves
 * decay and drop saplings nearby, one of those saplings gets planted there.
 */
final class Replant {
	private Replant() {}

	private static final class Pending {
		final ServerLevel level; final BlockPos pos; final Block sapling; final long expires;
		Pending(ServerLevel level, BlockPos pos, Block sapling, long expires) {
			this.level = level; this.pos = pos; this.sapling = sapling; this.expires = expires;
		}
	}

	private static final List<Pending> PENDING = new ArrayList<>();

	static boolean canPlant(ServerLevel level, BlockPos pos, Block sapling) {
		return level.getBlockState(pos).isAir()
			&& level.getBlockState(pos.below()).is(BlockTags.DIRT)
			&& sapling.defaultBlockState().canSurvive(level, pos);
	}

	static boolean place(ServerLevel level, BlockPos pos, Block sapling) {
		if (!canPlant(level, pos, sapling)) return false;
		level.setBlock(pos, sapling.defaultBlockState(), 3);
		return true;
	}

	static void queue(ServerLevel level, BlockPos pos, Block sapling) {
		PENDING.add(new Pending(level, pos.immutable(), sapling, level.getGameTime() + GameTweaks.CONFIG.replantWaitTicks));
	}

	static void init() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (PENDING.isEmpty() || level.getGameTime() % 10 != 0) return;
			long now = level.getGameTime();
			Iterator<Pending> it = PENDING.iterator();
			while (it.hasNext()) {
				Pending p = it.next();
				if (p.level != level) continue;
				if (now > p.expires || !canPlant(level, p.pos, p.sapling)) { it.remove(); continue; }
				List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class,
					new AABB(p.pos).inflate(10), e -> e.getItem().is(p.sapling.asItem()));
				if (items.isEmpty()) continue;
				ItemEntity e = items.get(0);
				ItemStack left = e.getItem().copy();
				left.shrink(1);
				if (left.isEmpty()) e.discard(); else e.setItem(left);
				place(level, p.pos, p.sapling);
				it.remove();
			}
		});
	}
}
