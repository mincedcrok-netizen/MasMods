package dev.mas.gametweaks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

final class TreeMiner {
	private TreeMiner() {}

	static void handle(ServerLevel level, ServerPlayer player, BlockPos origin, BlockState broken) {
		Config cfg = GameTweaks.CONFIG;
		if (!cfg.treeMinerEnabled) return;
		if (FungusMiner.handle(level, player, origin, broken)) return; // nether trees + huge mushrooms
		if (!broken.is(BlockTags.LOGS)) return;
		if (!player.getMainHandItem().is(ItemTags.AXES)) return;
		Block logBlock = broken.getBlock();

		// 1) all connected logs of the same type, above AND below the log you broke
		Set<BlockPos> visited = new HashSet<>();
		LinkedHashSet<BlockPos> logs = new LinkedHashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		queue.add(origin);
		visited.add(origin);
		while (!queue.isEmpty() && logs.size() < cfg.treeMaxBlocks) {
			BlockPos p = queue.poll();
			for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dy == 0 && dz == 0) continue;
				BlockPos n = p.offset(dx, dy, dz);
				if (Math.abs(n.getY() - origin.getY()) > 48) continue;
				if (Math.abs(n.getX() - origin.getX()) > 12 || Math.abs(n.getZ() - origin.getZ()) > 12) continue;
				if (!visited.add(n)) continue;
				if (level.getBlockState(n).is(logBlock)) {
					logs.add(n);
					queue.add(n);
				}
			}
		}
		if (logs.isEmpty()) return;

		// 2) is it a real tree? natural leaves must hang off these logs
		Set<BlockPos> leaves = findLeaves(level, logs, origin);
		if (cfg.treeRequireNaturalLeaves && leaves.size() < cfg.treeMinLeaves) return;

		// 3) chop
		List<ItemStack> sink = new ArrayList<>();
		for (BlockPos p : logs) {
			if (Breaker.toolAlmostDead(player, cfg.treeDamageTool)) break;
			Breaker.breakExtra(level, player, p, sink, cfg.treeDamageTool);
		}

		// 4) crouch = replant (also handles 2x2 trees: every base log gets a sapling)
		if (cfg.replantOnSneak && player.isShiftKeyDown()) {
			List<BlockPos> bases = new ArrayList<>();
			bases.add(origin);
			bases.addAll(logs);
			replant(level, player, logBlock, bases, sink);
		}

		if (cfg.pileDrops) Breaker.flush(level, origin, sink);
		if (cfg.fastLeafDecay) LeafDecay.queue(level, leaves);
	}

	/** Non-persistent leaves reachable from the logs through leaf blocks (same idea as vanilla leaf distance). */
	private static Set<BlockPos> findLeaves(ServerLevel level, Set<BlockPos> logs, BlockPos origin) {
		Set<BlockPos> found = new LinkedHashSet<>();
		Map<BlockPos, Integer> depth = new HashMap<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		for (BlockPos l : logs) { depth.put(l, 0); queue.add(l); }
		depth.put(origin, 0);
		queue.add(origin);
		while (!queue.isEmpty() && found.size() < 700) {
			BlockPos p = queue.poll();
			int d = depth.get(p);
			if (d >= 6) continue;
			for (Direction dir : Direction.values()) {
				BlockPos n = p.relative(dir);
				if (depth.containsKey(n)) continue;
				BlockState s = level.getBlockState(n);
				if (s.is(BlockTags.LEAVES) && s.hasProperty(LeavesBlock.PERSISTENT) && !s.getValue(LeavesBlock.PERSISTENT)) {
					depth.put(n, d + 1);
					found.add(n);
					queue.add(n);
				}
			}
		}
		return found;
	}

	private static void replant(ServerLevel level, ServerPlayer player, Block logBlock, List<BlockPos> bases, List<ItemStack> sink) {
		Optional<Block> sapling = saplingFor(logBlock);
		if (sapling.isEmpty()) return;
		Block sap = sapling.get();
		Item sapItem = sap.asItem();
		Config cfg = GameTweaks.CONFIG;
		for (BlockPos p : bases) {
			if (!Replant.canPlant(level, p, sap)) continue;
			if (cfg.replantFreeSapling || takeOne(player, sink, sapItem)) {
				Replant.place(level, p, sap);
			} else {
				Replant.queue(level, p, sap); // wait for sapling drops from the leaves
			}
		}
	}

	private static boolean takeOne(ServerPlayer player, List<ItemStack> sink, Item item) {
		for (ItemStack s : sink) {
			if (s.is(item) && !s.isEmpty()) { s.shrink(1); return true; }
		}
		var inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(item) && !s.isEmpty()) { s.shrink(1); return true; }
		}
		return false;
	}

	private static Optional<Block> saplingFor(Block log) {
		String path = BuiltInRegistries.BLOCK.getKey(log).getPath();
		String sap = path.equals("mangrove_log") ? "mangrove_propagule" : path.replace("_log", "_sapling");
		return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("minecraft", sap));
	}
}
