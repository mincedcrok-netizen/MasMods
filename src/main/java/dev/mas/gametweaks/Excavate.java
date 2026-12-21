package dev.mas.gametweaks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The "Excavate" enchantment (defined in the datapack part of this mod) breaks a flat
 * 3x3 (or 5x5) area around the block you mine, facing the way you're looking.
 */
final class Excavate {
	private Excavate() {}

	static final ResourceKey<Enchantment> KEY =
		ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("gametweaks", "excavate"));

	static boolean has(ItemStack tool) {
		for (Holder<Enchantment> h : tool.getEnchantments().keySet()) {
			if (h.is(KEY)) return true;
		}
		return false;
	}

	static void handle(ServerLevel level, ServerPlayer player, BlockPos origin, BlockState broken) {
		Config cfg = GameTweaks.CONFIG;
		if (!cfg.excavateEnabled) return;
		if (cfg.excavatePauseOnSneak && player.isShiftKeyDown()) return;
		ItemStack start = player.getMainHandItem();
		if (start.isEmpty() || !has(start)) return;
		// only when the tool is actually good for the block you broke
		if (start.getDestroySpeed(broken) <= 1.0F) return;

		// which flat plane to dig: perpendicular to the way you're looking
		Vec3 look = player.getLookAngle();
		double ax = Math.abs(look.x), ay = Math.abs(look.y), az = Math.abs(look.z);
		int r = Math.max(1, Math.min(2, cfg.excavateRadius));

		List<BlockPos> targets = new ArrayList<>();
		for (int a = -r; a <= r; a++) {
			for (int b = -r; b <= r; b++) {
				if (a == 0 && b == 0) continue;
				if (ay >= ax && ay >= az) targets.add(origin.offset(a, 0, b));
				else if (ax >= az) targets.add(origin.offset(0, a, b));
				else targets.add(origin.offset(a, b, 0));
			}
		}

		List<ItemStack> sink = new ArrayList<>();
		for (BlockPos n : targets) {
			if (Breaker.toolAlmostDead(player, cfg.excavateDamageTool)) break;
			ItemStack tool = player.getMainHandItem();
			BlockState s = level.getBlockState(n);
			if (s.isAir() || s.getDestroySpeed(level, n) < 0) continue;      // air / bedrock
			if (level.getBlockEntity(n) != null) continue;                    // chests, furnaces...
			if (!tool.isCorrectToolForDrops(s) || tool.getDestroySpeed(s) <= 1.0F) continue;
			Breaker.breakExtra(level, player, n, sink, cfg.excavateDamageTool);
		}
		if (cfg.pileDrops) Breaker.flush(level, origin, sink);
	}
}
