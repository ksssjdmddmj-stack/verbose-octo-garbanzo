package dev.starforge;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class StarforgeMod implements ModInitializer {
    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(Net.Action.TYPE, Net.Action.CODEC);
        PayloadTypeRegistry.playS2C().register(Net.State.TYPE, Net.State.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Net.Action.TYPE,
                (payload, context) -> Watch.act(context.player(), payload));
        ServerTickEvents.END_SERVER_TICK.register(Watch::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Watch.stopAll());
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> Effect.checkLeftover(entity));
    }
}
