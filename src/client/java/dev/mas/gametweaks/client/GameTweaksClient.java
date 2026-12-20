package dev.mas.gametweaks.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mas.gametweaks.VeinKeyPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class GameTweaksClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY =
		KeyMapping.Category.register(Identifier.fromNamespaceAndPath("gametweaks", "main"));

	private static KeyMapping veinKey;
	private static KeyMapping settingsKey;
	private boolean lastSent = false;

	@Override
	public void onInitializeClient() {
		veinKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.gametweaks.vein_miner", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, CATEGORY));
		settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.gametweaks.settings", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, CATEGORY));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			// open settings page
			while (settingsKey.consumeClick()) {
				client.gui.setScreen(new SettingsScreen());
			}
			// tell the server whenever the vein key state changes
			if (client.player == null) { lastSent = false; return; }
			boolean down = veinKey.isDown();
			if (down != lastSent) {
				lastSent = down;
				ClientPlayNetworking.send(new VeinKeyPayload(down));
			}
		});
	}
}
