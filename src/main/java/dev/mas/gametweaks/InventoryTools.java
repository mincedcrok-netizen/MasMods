package dev.mas.gametweaks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Sort your inventory, and dump matching items into nearby chests. Hotbar is never touched. */
final class InventoryTools {
	private InventoryTools() {}

	private static final int FIRST = 9;   // first main-inventory slot (after the hotbar)
	private static final int END = 36;    // one past the last main-inventory slot

	static void handle(ServerPlayer player, int action) {
		if (player.isSpectator() || !player.isAlive()) return;
		if (action == ActionPayload.SORT) {
			sort(player);
			player.sendSystemMessage(Component.literal("Inventory sorted"));
		} else if (action == ActionPayload.QUICK_STACK) {
			quickStack(player);
		}
	}

	// ---------------- sort ----------------
	private static void sort(ServerPlayer player) {
		Inventory inv = player.getInventory();

		// merge partial stacks together first
		List<ItemStack> merged = new ArrayList<>();
		for (int i = FIRST; i < END; i++) {
			ItemStack s = inv.getItem(i).copy();
			if (s.isEmpty()) continue;
			for (ItemStack m : merged) {
				if (m.getCount() < m.getMaxStackSize() && ItemStack.isSameItemSameComponents(m, s)) {
					int move = Math.min(s.getCount(), m.getMaxStackSize() - m.getCount());
					m.grow(move);
					s.shrink(move);
					if (s.isEmpty()) break;
				}
			}
			if (!s.isEmpty()) merged.add(s);
		}

		// then sort by item name, biggest stacks first
		merged.sort(Comparator
			.comparing((ItemStack s) -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString())
			.thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()));

		for (int i = 0; i < END - FIRST; i++) {
			inv.setItem(FIRST + i, i < merged.size() ? merged.get(i) : ItemStack.EMPTY);
		}
		player.containerMenu.broadcastChanges();
	}

	// ---------------- quick stack ----------------
	private static void quickStack(ServerPlayer player) {
		ServerLevel level = (ServerLevel) player.level();
		Inventory inv = player.getInventory();
		int r = Math.max(1, Math.min(16, GameTweaks.CONFIG.quickStackRadius));
		BlockPos center = player.blockPosition();

		int movedItems = 0;
		int boxesUsed = 0;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
			BlockEntity be = level.getBlockEntity(pos);
			if (!(be instanceof ChestBlockEntity) && !(be instanceof BarrelBlockEntity)) continue;
			Container box = (Container) be;

			int before = movedItems;
			for (int i = FIRST; i < END; i++) {
				ItemStack s = inv.getItem(i);
				if (s.isEmpty() || !containsItem(box, s)) continue;
				movedItems += deposit(box, s);
			}
			if (movedItems > before) {
				boxesUsed++;
				box.setChanged();
			}
		}
		player.containerMenu.broadcastChanges();
		player.sendSystemMessage(Component.literal(movedItems == 0
			? "Quick stack: nothing matched nearby chests"
			: "Quick stack: moved " + movedItems + " items into " + boxesUsed + " container(s)"));
	}

	/** Only items the container already holds get moved in (like normal quick stack). */
	private static boolean containsItem(Container box, ItemStack s) {
		for (int j = 0; j < box.getContainerSize(); j++) {
			ItemStack b = box.getItem(j);
			if (!b.isEmpty() && ItemStack.isSameItem(b, s)) return true;
		}
		return false;
	}

	/** Moves as much of s as fits into box. Returns how many items moved. s is shrunk in place. */
	private static int deposit(Container box, ItemStack s) {
		int moved = 0;
		// top up existing stacks
		for (int j = 0; j < box.getContainerSize() && !s.isEmpty(); j++) {
			ItemStack b = box.getItem(j);
			if (b.isEmpty() || b.getCount() >= b.getMaxStackSize()) continue;
			if (!ItemStack.isSameItemSameComponents(b, s)) continue;
			int move = Math.min(s.getCount(), b.getMaxStackSize() - b.getCount());
			b.grow(move);
			s.shrink(move);
			moved += move;
		}
		// then empty slots
		for (int j = 0; j < box.getContainerSize() && !s.isEmpty(); j++) {
			if (!box.getItem(j).isEmpty() || !box.canPlaceItem(j, s)) continue;
			int move = Math.min(s.getCount(), s.getMaxStackSize());
			box.setItem(j, s.split(move));
			moved += move;
		}
		return moved;
	}
}
