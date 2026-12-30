package dev.ultimates;

import dev.ultimates.net.CastPayload;
import dev.ultimates.net.FxPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;

public class UltimatesMod implements ModInitializer {
    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(CastPayload.TYPE, CastPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(FxPayload.TYPE, FxPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(CastPayload.TYPE,
                (payload, context) -> Abilities.cast(context.player(), payload.ability()));

        ServerTickEvents.END_SERVER_TICK.register(server -> Abilities.tick());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Abilities.stopAll());
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> Prop.checkLeftover(entity));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(
                (entity, source, amount) -> !Abilities.shielded(entity, source));

        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
                dispatcher.register(Commands.literal("ult")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("village").executes(ctx -> {
                            Arenas.village(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("cliff").executes(ctx -> {
                            Arenas.cliff(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))));
    }
}
