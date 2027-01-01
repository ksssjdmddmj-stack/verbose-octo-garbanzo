package com.springlock.client;

import com.springlock.SpringSuitItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** Client-only entry points. Only ever reached through DistExecutor or client event classes. */
public class ClientHooks {
	public static void openSpringScreen() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		ItemStack suit = SpringSuitItem.findSuit(mc.player);
		if (suit.isEmpty()) {
			return;
		}
		mc.setScreen(new SpringScreen(SpringSuitItem.getMask(suit)));
	}
}
