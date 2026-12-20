package dev.mas.gametweaks;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

/**
 * After a tree is cut, leaves that lost their logs get a nudge so they decay in a few
 * seconds instead of minutes. Vanilla still decides which ones are orphaned (distance 7),
 * so leaves that belong to another tree are left alone.
 */
final class LeafDecay {
	private LeafDecay() {}

	private static final class Entry {
		final ServerLevel level; final BlockPos pos; final long due; final int tries;
		Entry(ServerLevel level, BlockPos pos, long due, int tries) {
			this.level = level; this.pos = pos; this.due = due; this.tries = tries;
		}
	}

	private static final List<Entry> PENDING = new ArrayList<>();

	static void queue(ServerLevel level, Collection<BlockPos> leaves) {
		long due = level.getGameTime() + GameTweaks.CONFIG.leafDecayDelayTicks;
		for (BlockPos p : leaves) PENDING.add(new Entry(level, p.immutable(), due, 0));
	}

	static void init() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (PENDING.isEmpty()) return;
			long now = level.getGameTime();
			int budget = GameTweaks.CONFIG.leafBatchPerTick;
			List<Entry> requeue = new ArrayList<>();
			Iterator<Entry> it = PENDING.iterator();
			while (it.hasNext() && budget > 0) {
				Entry e = it.next();
				if (e.level != level || e.due > now) continue;
				it.remove();
				budget--;
				BlockState s = level.getBlockState(e.pos);
				if (!s.is(BlockTags.LEAVES) || !s.hasProperty(LeavesBlock.PERSISTENT) || s.getValue(LeavesBlock.PERSISTENT)) continue;
				if (s.getValue(LeavesBlock.DISTANCE) >= 7) {
					s.randomTick(level, e.pos, level.getRandom());
				} else if (e.tries < 6) {
					requeue.add(new Entry(level, e.pos, now + 10, e.tries + 1)); // distances still updating
				}
			}
			PENDING.addAll(requeue);
		});
	}
}
