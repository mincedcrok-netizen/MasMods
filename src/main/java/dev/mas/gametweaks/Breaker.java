package dev.mas.gametweaks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Shared "break one extra block like the player did" logic. */
final class Breaker {
	private Breaker() {}

	static boolean toolAlmostDead(ServerPlayer player, boolean damageEnabled) {
		ItemStack t = player.getMainHandItem();
		if (t.isEmpty()) return true;
		return damageEnabled && t.isDamageableItem() && t.getDamageValue() >= t.getMaxDamage() - 1;
	}

	/** Breaks pos. Drops are added to sink (if piling) or popped in place. */
	static void breakExtra(ServerLevel level, ServerPlayer player, BlockPos pos, List<ItemStack> sink, boolean damageTool) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) return;
		Config cfg = GameTweaks.CONFIG;
		ItemStack tool = player.getMainHandItem();

		if (!player.isCreative()) {
			BlockEntity be = level.getBlockEntity(pos);
			List<ItemStack> drops = Block.getDrops(state, level, pos, be, player, tool);
			if (cfg.pileDrops) {
				sink.addAll(drops);
			} else {
				for (ItemStack d : drops) Block.popResource(level, pos, d);
			}
			state.spawnAfterBreak(level, pos, tool, true, player); // xp etc.
			if (damageTool) tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
			player.causeFoodExhaustion(cfg.exhaustionPerExtraBlock);
		}
		level.destroyBlock(pos, false, player); // effects + removal, no vanilla drops
	}

	/** Pop everything that's left in the pile at one spot. */
	static void flush(ServerLevel level, BlockPos at, List<ItemStack> sink) {
		for (ItemStack s : sink) {
			if (!s.isEmpty()) Block.popResource(level, at, s);
		}
		sink.clear();
	}
}
