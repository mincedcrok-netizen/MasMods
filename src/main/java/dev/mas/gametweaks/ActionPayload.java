package dev.mas.gametweaks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client -> server: do an inventory action. 0 = sort inventory, 1 = quick stack. */
public record ActionPayload(int action) implements CustomPacketPayload {
	public static final int SORT = 0;
	public static final int QUICK_STACK = 1;

	public static final CustomPacketPayload.Type<ActionPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("gametweaks", "action"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC =
		StreamCodec.composite(ByteBufCodecs.VAR_INT, ActionPayload::action, ActionPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
