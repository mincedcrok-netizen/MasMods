package dev.mas.gametweaks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/**
 * Crimson/warped trees and huge mushrooms. They have no leaves, so their "canopy"
 * (wart blocks, shroomlight, mushroom caps) is broken together with the stem.
 * Only the stem costs durability.
 */
final class FungusMiner {
	private FungusMiner() {}

	private static final Set<String> NETHER_CAPS = Set.of("nether_wart_block", "warped_wart_block", "shroomlight");
	private static final Set<String> MUSHROOM_CAPS = Set.of("red_mushroom_block", "brown_mushroom_block");

	private static String name(BlockState s) {
		Block b = s.getBlock();
		return BuiltInRegistries.BLOCK.getKey(b).getPath();
	}

	/** Returns true if the broken block was a fungus stem (handled here). */
	static boolean handle(ServerLevel level, ServerPlayer player, BlockPos origin, BlockState broken) {
		Config cfg = GameTweaks.CONFIG;
		String stem = name(broken);
		boolean nether = stem.equals("crimson_stem") || stem.equals("warped_stem");
		boolean mushroom = stem.equals("mushroom_stem");
		if (!nether && !mushroom) return false;
		if (!cfg.treeMinerFungi || !player.getMainHandItem().is(ItemTags.AXES)) return true;

		Set<String> capNames = nether ? NETHER_CAPS : MUSHROOM_CAPS;
		Set<BlockPos> stems = flood(level, origin, List.of(origin), Set.of(stem), cfg.treeMaxBlocks, 6);
		List<BlockPos> seeds = new ArrayList<>(stems);
		seeds.add(origin);
		Set<BlockPos> caps = flood(level, origin, seeds, capNames, 400, 6);

		// a real giant fungus has a decent canopy; a few decorative blocks don't count
		if (cfg.treeRequireNaturalLeaves && caps.size() < 6) return true;

		List<ItemStack> sink = new ArrayList<>();
		for (BlockPos p : stems) {
			if (Breaker.toolAlmostDead(player, cfg.treeDamageTool)) break;
			Breaker.breakExtra(level, player, p, sink, cfg.treeDamageTool);
		}
		for (BlockPos p : caps) {
			if (player.getMainHandItem().isEmpty()) break;
			Breaker.breakExtra(level, player, p, sink, false);
		}
		if (cfg.pileDrops) Breaker.flush(level, origin, sink);
		return true;
	}

	/** Connected blocks (incl. diagonals) whose name is in "names", within "radius" of origin sideways. */
	private static Set<BlockPos> flood(ServerLevel level, BlockPos origin, List<BlockPos> seeds, Set<String> names, int max, int radius) {
		Set<BlockPos> visited = new HashSet<>(seeds);
		LinkedHashSet<BlockPos> found = new LinkedHashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>(seeds);
		while (!queue.isEmpty() && found.size() < max) {
			BlockPos p = queue.poll();
			for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
				BlockPos n = p.offset(dx, dy, dz);
				if (Math.abs(n.getX() - origin.getX()) > radius || Math.abs(n.getZ() - origin.getZ()) > radius) continue;
				if (Math.abs(n.getY() - origin.getY()) > 40) continue;
				if (!visited.add(n)) continue;
				if (names.contains(name(level.getBlockState(n))) && found.size() < max) {
					found.add(n);
					queue.add(n);
				}
			}
		}
		return found;
	}
}
