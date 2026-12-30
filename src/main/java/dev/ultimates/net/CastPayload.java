package dev.ultimates.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CastPayload(int ability) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CastPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("ultimates", "cast"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CastPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, CastPayload::ability, CastPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
