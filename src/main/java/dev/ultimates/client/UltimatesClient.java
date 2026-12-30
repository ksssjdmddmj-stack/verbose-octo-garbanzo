package dev.ultimates.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ultimates.net.CastPayload;
import dev.ultimates.net.FxPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class UltimatesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("ultimates", "main"));
        KeyMapping flip = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.ultimates.world_flip", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, category));
        KeyMapping dragon = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.ultimates.storm_dragon", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, category));

        ClientPlayNetworking.registerGlobalReceiver(FxPayload.TYPE,
                (payload, context) -> ClientFx.receive(payload));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (flip.consumeClick()) {
                if (mc.player != null) ClientPlayNetworking.send(new CastPayload(0));
            }
            while (dragon.consumeClick()) {
                if (mc.player != null) ClientPlayNetworking.send(new CastPayload(1));
            }
            ClientFx.tick(mc);
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("ultimates", "fx"),
                (graphics, delta) -> ClientFx.hud(graphics));
    }
}
