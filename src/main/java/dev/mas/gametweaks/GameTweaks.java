package dev.mas.gametweaks;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GameTweaks implements ModInitializer {
	public static final String MOD_ID = "gametweaks";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Config CONFIG = new Config();
	/** Players currently holding the vein miner key. */
	public static final Set<UUID> VEIN_HELD = ConcurrentHashMap.newKeySet();

	@Override
	public void onInitialize() {
		CONFIG = Config.load();

		// key state from clients
		PayloadTypeRegistry.serverboundPlay().register(VeinKeyPayload.TYPE, VeinKeyPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(VeinKeyPayload.TYPE, (payload, context) -> {
			UUID id = context.player().getUUID();
			if (payload.held()) VEIN_HELD.add(id); else VEIN_HELD.remove(id);
		});
		// inventory actions (sort / quick stack)
		PayloadTypeRegistry.serverboundPlay().register(ActionPayload.TYPE, ActionPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (payload, context) ->
			InventoryTools.handle(context.player(), payload.action()));

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			VEIN_HELD.remove(handler.getPlayer().getUUID()));

		// block breaking
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (!(world instanceof ServerLevel level) || !(player instanceof ServerPlayer sp)) return;
			Excavate.handle(level, sp, pos, state);
			TreeMiner.handle(level, sp, pos, state);
			VeinMiner.handle(level, sp, pos, state);
		});

		LeafDecay.init();
		Replant.init();
		CropHarvest.init();

		// death coordinates
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!CONFIG.deathCoords || !(entity instanceof ServerPlayer p)) return;
			String dim = "a custom dimension";
			var key = p.level().dimension();
			if (key == Level.OVERWORLD) dim = "the Overworld";
			else if (key == Level.NETHER) dim = "the Nether";
			else if (key == Level.END) dim = "the End";
			p.sendSystemMessage(Component.literal(String.format(
				"You died at X: %d  Y: %d  Z: %d in %s",
				p.getBlockX(), p.getBlockY(), p.getBlockZ(), dim)));
		});

		LOGGER.info("Game Tweaks loaded");
	}
}
