package dev.mas.gametweaks.client;

import dev.mas.gametweaks.Config;
import dev.mas.gametweaks.GameTweaks;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Settings page built only from vanilla widgets. Opens with the Settings key (default K). Hover a button for details. */
public class SettingsScreen extends Screen {
	private static final int COL_W = 150;
	private int index;

	public SettingsScreen() {
		super(Component.literal("Game Tweaks"));
	}

	@Override
	protected void init() {
		index = 0;
		Config c = GameTweaks.CONFIG;

		Button title = Button.builder(this.title, b -> {})
			.bounds(this.width / 2 - 100, 6, 200, 20)
			.tooltip(Tooltip.create(Component.literal("Hover any button to see what it does. Changes save when you press Done.")))
			.build();
		addRenderableWidget(title);

		toggle("Fullbright", "See everything at full brightness, even in caves and at night. Only changes your own screen. Quick toggle: B.",
			c.fullbright, v -> c.fullbright = v);
		toggle("Auto tool swap", "When you start mining a block, your hotbar jumps to the fastest tool for it (axe for logs, pickaxe for stone...). Tools about to break are skipped.",
			c.autoToolSwap, v -> c.autoToolSwap = v);
		toggle("Tree miner", "Breaking a log with an axe chops the whole tree, above and below the log you hit.",
			c.treeMinerEnabled, v -> c.treeMinerEnabled = v);
		toggle("Nether trees + mushrooms", "Tree miner also chops crimson and warped trees and huge mushrooms. Break the stem with an axe.",
			c.treeMinerFungi, v -> c.treeMinerFungi = v);
		toggle("Only natural trees", "Tree miner ignores logs that have no natural leaves around them, so your wooden builds are safe.",
			c.treeRequireNaturalLeaves, v -> c.treeRequireNaturalLeaves = v);
		toggle("Fast leaf decay", "Leaves left behind by a chopped tree disappear within seconds instead of minutes.",
			c.fastLeafDecay, v -> c.fastLeafDecay = v);
		toggle("Replant on crouch", "Crouch while chopping a tree to plant saplings where the trunk stood.",
			c.replantOnSneak, v -> c.replantOnSneak = v);
		toggle("Free saplings", "Replant even if you have no sapling. Off: uses a sapling from your inventory, or waits for one to drop from the leaves.",
			c.replantFreeSapling, v -> c.replantFreeSapling = v);
		toggle("Tree uses durability", "Every extra log costs your axe durability. Off: extra logs are free.",
			c.treeDamageTool, v -> c.treeDamageTool = v);
		toggle("Vein miner", "Mining an ore with a pickaxe breaks the whole connected vein (deepslate versions included).",
			c.veinMinerEnabled, v -> c.veinMinerEnabled = v);
		toggle("Vein always on", "On: always active, hold V to mine a single ore normally. Off: only active while you hold V.",
			c.veinAlwaysOn, v -> c.veinAlwaysOn = v);
		toggle("Vein uses durability", "Every extra ore costs your pickaxe durability. Off: extra ores are free.",
			c.veinDamageTool, v -> c.veinDamageTool = v);
		toggle("Excavate enchant", "Tools enchanted with Excavate mine a flat area (3x3) around the block you break.",
			c.excavateEnabled, v -> c.excavateEnabled = v);
		toggle("Crouch pauses Excavate", "Hold crouch to mine just a single block, even with Excavate.",
			c.excavatePauseOnSneak, v -> c.excavatePauseOnSneak = v);
		toggle("Excavate uses durability", "Every extra block costs durability. Off: extra blocks are free.",
			c.excavateDamageTool, v -> c.excavateDamageTool = v);
		toggle("Crop harvest", "Right-click a fully grown wheat, carrot, potato, beetroot or nether wart to harvest and replant it. Crouch to skip.",
			c.cropHarvestEnabled, v -> c.cropHarvestEnabled = v);
		toggle("Pile drops", "Everything from extra blocks pops out at the block you broke, so you pick it up in one spot.",
			c.pileDrops, v -> c.pileDrops = v);
		toggle("Death coords", "Shows your coordinates and dimension in chat when you die.",
			c.deathCoords, v -> c.deathCoords = v);

		cycle("Excavate radius", "1 = 3x3 area, 2 = 5x5 area. Click to change.",
			new int[] {1, 2}, () -> c.excavateRadius, v -> c.excavateRadius = v);
		cycle("Max tree blocks", "The most logs one chop can break. Higher = bigger trees, more lag.",
			new int[] {64, 128, 256, 512}, () -> c.treeMaxBlocks, v -> c.treeMaxBlocks = v);
		cycle("Max vein blocks", "The most ores one vein mine can break.",
			new int[] {16, 32, 64, 128, 256}, () -> c.veinMaxBlocks, v -> c.veinMaxBlocks = v);
		cycle("Leaf decay delay", "Ticks to wait before leaves start decaying (20 ticks = 1 second).",
			new int[] {5, 10, 20, 40}, () -> c.leafDecayDelayTicks, v -> c.leafDecayDelayTicks = v);
		cycle("Quick stack range", "How many blocks around you Quick Stack (Z) looks for chests and barrels. Sort inventory is R.",
			new int[] {4, 6, 8, 12}, () -> c.quickStackRadius, v -> c.quickStackRadius = v);

		addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
			.bounds(this.width / 2 - 100, this.height - 28, 200, 20).build());
	}

	private int[] next() {
		int gap = 10;
		int x = (index % 2 == 0) ? this.width / 2 - COL_W - gap / 2 : this.width / 2 + gap / 2;
		int y = 30 + (index / 2) * 22;
		index++;
		return new int[] {x, y};
	}

	private void toggle(String label, String desc, boolean value, Consumer<Boolean> setter) {
		int[] p = next();
		addRenderableWidget(CycleButton.onOffBuilder(value)
			.withTooltip(v -> Tooltip.create(Component.literal(desc)))
			.create(p[0], p[1], COL_W, 20, Component.literal(label), (btn, v) -> setter.accept(v)));
	}

	private void cycle(String label, String desc, int[] options, IntSupplier get, IntConsumer set) {
		int[] p = next();
		Button b = Button.builder(Component.literal(label + ": " + get.getAsInt()), btn -> {
			int cur = get.getAsInt();
			int idx = -1;
			for (int k = 0; k < options.length; k++) if (options[k] == cur) idx = k;
			int nxt = options[(idx + 1) % options.length];
			set.accept(nxt);
			btn.setMessage(Component.literal(label + ": " + nxt));
		}).bounds(p[0], p[1], COL_W, 20)
			.tooltip(Tooltip.create(Component.literal(desc)))
			.build();
		addRenderableWidget(b);
	}

	@Override
	public void onClose() {
		GameTweaks.CONFIG.save();
		super.onClose();
	}
}
