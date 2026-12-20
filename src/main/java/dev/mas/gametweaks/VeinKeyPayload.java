package dev.mas.gametweaks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client -> server: is the vein miner key held right now? */
public record VeinKeyPayload(boolean held) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<VeinKeyPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("gametweaks", "vein_key"));

	public static final StreamCodec<RegistryFriendlyByteBuf, VeinKeyPayload> CODEC =
		StreamCodec.composite(ByteBufCodecs.BOOL, VeinKeyPayload::held, VeinKeyPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
