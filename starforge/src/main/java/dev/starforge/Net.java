package dev.starforge;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class Net {
    private Net() {}

    /** Client to server. */
    public record Action(int kind, int form) implements CustomPacketPayload {
        public static final int TRANSFORM = 0;
        public static final int FIRST = 1;
        public static final int SECOND = 2;

        public static final CustomPacketPayload.Type<Action> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("starforge", "action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Action::kind,
                ByteBufCodecs.VAR_INT, Action::form,
                Action::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server to client: who is in which form (-1 for human), and for how long. */
    public record State(int entityId, int form, int ticks) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<State> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("starforge", "state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, State::entityId,
                ByteBufCodecs.VAR_INT, State::form,
                ByteBufCodecs.VAR_INT, State::ticks,
                State::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
