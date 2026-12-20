package dev.mas.gametweaks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

final class VeinMiner {
	private VeinMiner() {}

	static void handle(ServerLevel level, ServerPlayer player, BlockPos origin, BlockState broken) {
		Config cfg = GameTweaks.CONFIG;
		if (!cfg.veinMinerEnabled) return;
		boolean keyHeld = GameTweaks.VEIN_HELD.contains(player.getUUID());
		// always-on: holding the key pauses it. otherwise: only works while held.
		boolean active = cfg.veinAlwaysOn ? !keyHeld : keyHeld;
		if (!active) return;

		ItemStack tool = player.getMainHandItem();
		if (!tool.is(ItemTags.PICKAXES) || !tool.isCorrectToolForDrops(broken)) return;

		String family = family(broken.getBlock());
		if (family == null) return;

		Set<BlockPos> visited = new HashSet<>();
		List<BlockPos> vein = new ArrayList<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		queue.add(origin);
		visited.add(origin);
		while (!queue.isEmpty() && vein.size() < cfg.veinMaxBlocks) {
			BlockPos p = queue.poll();
			for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dy == 0 && dz == 0) continue;
				BlockPos n = p.offset(dx, dy, dz);
				if (!visited.add(n)) continue;
				BlockState s = level.getBlockState(n);
				if (family.equals(family(s.getBlock()))) {
					vein.add(n);
					queue.add(n);
					if (vein.size() >= cfg.veinMaxBlocks) break;
				}
			}
		}

		List<ItemStack> sink = new ArrayList<>();
		for (BlockPos p : vein) {
			if (Breaker.toolAlmostDead(player, cfg.veinDamageTool)) break;
			Breaker.breakExtra(level, player, p, sink, cfg.veinDamageTool);
		}
		if (cfg.pileDrops) Breaker.flush(level, origin, sink);
	}

	/** Same family for normal + deepslate variants; null if the block isn't in the config list. */
	private static String family(Block block) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(block);
		if (!GameTweaks.CONFIG.veinSet().contains(id.toString())) return null;
		String path = id.getPath();
		return path.startsWith("deepslate_") ? path.substring("deepslate_".length()) : path;
	}
}
