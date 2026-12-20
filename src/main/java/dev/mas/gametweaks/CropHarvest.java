package dev.mas.gametweaks;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Right-click a fully grown crop: harvest it and it grows back from age 0 (costs one seed). */
final class CropHarvest {
	private CropHarvest() {}

	static void init() {
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (!GameTweaks.CONFIG.cropHarvestEnabled) return InteractionResult.PASS;
			if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || player.isShiftKeyDown()) return InteractionResult.PASS;
			if (!(world instanceof ServerLevel level) || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;

			BlockPos pos = hit.getBlockPos();
			BlockState state = level.getBlockState(pos);
			BlockState reset = grownReset(state);
			if (reset == null) return InteractionResult.PASS;

			ItemStack tool = sp.getMainHandItem();
			List<ItemStack> drops = Block.getDrops(state, level, pos, null, sp, tool);
			Item seed = state.getBlock().asItem();
			boolean tookSeed = false;
			for (ItemStack d : drops) {
				if (!tookSeed && d.is(seed)) { d.shrink(1); tookSeed = true; }
				if (!d.isEmpty()) Block.popResource(level, pos, d);
			}
			level.setBlock(pos, reset, 3);
			sp.swing(hand);
			return InteractionResult.SUCCESS;
		});
	}

	/** The state to put back after harvesting, or null if this isn't a fully grown crop. */
	private static BlockState grownReset(BlockState state) {
		Block b = state.getBlock();
		if (b instanceof CropBlock crop && crop.isMaxAge(state)) return crop.getStateForAge(0);
		if (b instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) >= 3) return state.setValue(NetherWartBlock.AGE, 0);
		return null;
	}
}
