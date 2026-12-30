package dev.ultimates.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record FxPayload(int kind, int ticks, float value) implements CustomPacketPayload {
    public static final int CAMERA = 0;
    public static final int SHAKE = 1;
    public static final int FLASH = 2;
    public static final int STORM = 3;
    public static final int COOLDOWN = 4;
    public static final int STOP = 5;

    public static final CustomPacketPayload.Type<FxPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("ultimates", "fx"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FxPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FxPayload::kind,
            ByteBufCodecs.VAR_INT, FxPayload::ticks,
            ByteBufCodecs.FLOAT, FxPayload::value,
            FxPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
