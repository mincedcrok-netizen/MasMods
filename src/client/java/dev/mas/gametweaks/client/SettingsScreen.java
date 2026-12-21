package dev.mas.gametweaks.client;

import dev.mas.gametweaks.Config;
import dev.mas.gametweaks.GameTweaks;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Simple settings page built only from vanilla widgets. Opens with the Settings key (default K). */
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

		Button title = Button.builder(this.title, b -> {}).bounds(this.width / 2 - 100, 6, 200, 20).build();
		title.active = false;
		addRenderableWidget(title);

		toggle("Fullbright", c.fullbright, v -> c.fullbright = v);
		toggle("Tree miner", c.treeMinerEnabled, v -> c.treeMinerEnabled = v);
		toggle("Vein miner", c.veinMinerEnabled, v -> c.veinMinerEnabled = v);
		toggle("Vein always on", c.veinAlwaysOn, v -> c.veinAlwaysOn = v);
		toggle("Only natural trees", c.treeRequireNaturalLeaves, v -> c.treeRequireNaturalLeaves = v);
		toggle("Fast leaf decay", c.fastLeafDecay, v -> c.fastLeafDecay = v);
		toggle("Replant on crouch", c.replantOnSneak, v -> c.replantOnSneak = v);
		toggle("Free saplings", c.replantFreeSapling, v -> c.replantFreeSapling = v);
		toggle("Crop harvest", c.cropHarvestEnabled, v -> c.cropHarvestEnabled = v);
		toggle("Pile drops", c.pileDrops, v -> c.pileDrops = v);
		toggle("Death coords", c.deathCoords, v -> c.deathCoords = v);
		toggle("Tree uses durability", c.treeDamageTool, v -> c.treeDamageTool = v);
		toggle("Vein uses durability", c.veinDamageTool, v -> c.veinDamageTool = v);
		toggle("Excavate enchant", c.excavateEnabled, v -> c.excavateEnabled = v);
		toggle("Crouch pauses Excavate", c.excavatePauseOnSneak, v -> c.excavatePauseOnSneak = v);
		toggle("Excavate uses durability", c.excavateDamageTool, v -> c.excavateDamageTool = v);
		cycle("Excavate radius", new int[] {1, 2}, () -> c.excavateRadius, v -> c.excavateRadius = v);
		cycle("Max tree blocks", new int[] {64, 128, 256, 512}, () -> c.treeMaxBlocks, v -> c.treeMaxBlocks = v);
		cycle("Max vein blocks", new int[] {16, 32, 64, 128, 256}, () -> c.veinMaxBlocks, v -> c.veinMaxBlocks = v);
		cycle("Leaf decay delay", new int[] {5, 10, 20, 40}, () -> c.leafDecayDelayTicks, v -> c.leafDecayDelayTicks = v);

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

	private void toggle(String label, boolean value, Consumer<Boolean> setter) {
		int[] p = next();
		addRenderableWidget(CycleButton.onOffBuilder(value)
			.create(p[0], p[1], COL_W, 20, Component.literal(label), (btn, v) -> setter.accept(v)));
	}

	private void cycle(String label, int[] options, IntSupplier get, IntConsumer set) {
		int[] p = next();
		Button b = Button.builder(Component.literal(label + ": " + get.getAsInt()), btn -> {
			int cur = get.getAsInt();
			int idx = -1;
			for (int k = 0; k < options.length; k++) if (options[k] == cur) idx = k;
			int nxt = options[(idx + 1) % options.length];
			set.accept(nxt);
			btn.setMessage(Component.literal(label + ": " + nxt));
		}).bounds(p[0], p[1], COL_W, 20).build();
		addRenderableWidget(b);
	}

	@Override
	public void onClose() {
		GameTweaks.CONFIG.save();
		super.onClose();
	}
}
