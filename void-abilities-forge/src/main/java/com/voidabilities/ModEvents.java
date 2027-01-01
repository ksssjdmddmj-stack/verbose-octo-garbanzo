package com.voidabilities;

import com.voidabilities.ability.Metamorphosis;
import com.voidabilities.ability.Possession;
import com.voidabilities.ability.Scheduler;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

@Mod.EventBusSubscriber(modid = VoidAbilitiesMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModEvents {
	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		Scheduler.tick();
		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		if (server != null) {
			Possession.tick(server);
		}
	}

	@SubscribeEvent
	public static void onDeath(LivingDeathEvent event) {
		// Eldritch Metamorphosis can cancel a fatal blow; otherwise possessed corpses rise.
		if (Metamorphosis.cancelDeath(event.getEntity())) {
			event.setCanceled(true);
			return;
		}
		Possession.onDeath(event.getEntity());
	}
}
