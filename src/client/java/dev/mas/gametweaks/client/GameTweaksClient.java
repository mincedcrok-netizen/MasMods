package dev.mas.gametweaks.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mas.gametweaks.ActionPayload;
import dev.mas.gametweaks.GameTweaks;
import dev.mas.gametweaks.VeinKeyPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class GameTweaksClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY =
		KeyMapping.Category.register(Identifier.fromNamespaceAndPath("gametweaks", "main"));

	private static KeyMapping veinKey;
	private static KeyMapping settingsKey;
	private static KeyMapping fullbrightKey;
	private static KeyMapping sortKey;
	private static KeyMapping quickStackKey;
	private boolean lastSent = false;
	private boolean fullbrightAdded = false;

	@Override
	public void onInitializeClient() {
		veinKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.gametweaks.vein_miner", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, CATEGORY));
		settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.gametweaks.settings", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, CATEGORY));
		fullbrightKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.gametweaks.fullbright", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, CATEGORY));

		sortKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.gametweaks.sort", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, CATEGORY));
		quickStackKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.gametweaks.quick_stack", InputConstants.Type.KEYBOARD, InputConstants.KEY_Z, CATEGORY));

		AutoToolSwap.init();

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			// open settings page
			while (settingsKey.consumeClick()) {
				client.gui.setScreen(new SettingsScreen());
			}

			// toggle fullbright
			while (fullbrightKey.consumeClick()) {
				GameTweaks.CONFIG.fullbright = !GameTweaks.CONFIG.fullbright;
				GameTweaks.CONFIG.save();
				if (client.player != null) {
					client.player.sendSystemMessage(Component.literal(
						"Fullbright: " + (GameTweaks.CONFIG.fullbright ? "ON" : "OFF")));
				}
			}

			if (client.player == null) { lastSent = false; fullbrightAdded = false; return; }

			// fullbright = a quiet, endless night vision effect on your own client
			if (GameTweaks.CONFIG.fullbright) {
				if (!client.player.hasEffect(MobEffects.NIGHT_VISION)) {
					client.player.addEffect(new MobEffectInstance(
						MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, true, false, false));
					fullbrightAdded = true;
				}
			} else if (fullbrightAdded) {
				client.player.removeEffect(MobEffects.NIGHT_VISION);
				fullbrightAdded = false;
			}

			// inventory actions run on the server
			while (sortKey.consumeClick()) ClientPlayNetworking.send(new ActionPayload(ActionPayload.SORT));
			while (quickStackKey.consumeClick()) ClientPlayNetworking.send(new ActionPayload(ActionPayload.QUICK_STACK));

			// tell the server whenever the vein key state changes
			boolean down = veinKey.isDown();
			if (down != lastSent) {
				lastSent = down;
				ClientPlayNetworking.send(new VeinKeyPayload(down));
			}
		});
	}
}
