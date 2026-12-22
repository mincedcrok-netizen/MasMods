package dev.mas.gametweaks.client;

import dev.mas.gametweaks.GameTweaks;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** When you start mining a block, jump to the fastest hotbar tool for it. */
final class AutoToolSwap {
	private AutoToolSwap() {}

	static void init() {
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
			if (!level.isClientSide() || !GameTweaks.CONFIG.autoToolSwap || player.isSpectator()) return InteractionResult.PASS;
			BlockState state = level.getBlockState(pos);
			if (state.isAir()) return InteractionResult.PASS;

			Inventory inv = player.getInventory();
			int current = inv.getSelectedSlot();
			float best = inv.getItem(current).getDestroySpeed(state);
			int bestSlot = current;
			for (int i = 0; i < 9; i++) {
				ItemStack s = inv.getItem(i);
				if (s.isEmpty()) continue;
				if (s.isDamageableItem() && s.getMaxDamage() - s.getDamageValue() <= 1) continue; // about to break
				float speed = s.getDestroySpeed(state);
				if (speed > best + 0.01f) { best = speed; bestSlot = i; }
			}
			if (bestSlot != current && best > 1.0f) inv.setSelectedSlot(bestSlot);
			return InteractionResult.PASS;
		});
	}
}
