package com.springlock.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.springlock.SpringLockMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public class ClientEvents {
	public static final KeyMapping MENU_KEY = new KeyMapping("key.springlock.menu",
			InputConstants.KEY_G, "key.categories.springlock");

	@Mod.EventBusSubscriber(modid = SpringLockMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
	public static class ModBus {
		@SubscribeEvent
		public static void registerKeys(RegisterKeyMappingsEvent event) {
			event.register(MENU_KEY);
		}
	}

	@Mod.EventBusSubscriber(modid = SpringLockMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
	public static class ForgeBus {
		@SubscribeEvent
		public static void onClientTick(TickEvent.ClientTickEvent event) {
			if (event.phase != TickEvent.Phase.END) {
				return;
			}
			while (MENU_KEY.consumeClick()) {
				Minecraft mc = Minecraft.getInstance();
				if (mc.player != null && mc.screen == null) {
					ClientHooks.openSpringScreen();
				}
			}
		}
	}
}
