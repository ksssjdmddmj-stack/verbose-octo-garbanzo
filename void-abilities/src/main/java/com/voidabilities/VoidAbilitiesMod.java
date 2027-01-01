package com.voidabilities;

import com.voidabilities.ability.Metamorphosis;
import com.voidabilities.ability.Possession;
import com.voidabilities.ability.Scheduler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VoidAbilitiesMod implements ModInitializer {
	public static final String MOD_ID = "voidabilities";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModEntities.register();
		ModItems.register();

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Scheduler.tick();
			Possession.tick(server);
		});

		// Eldritch Metamorphosis: survive a fatal blow while the ability is armed.
		ServerLivingEntityEvents.ALLOW_DEATH.register(Metamorphosis::allowDeath);

		// Possession: when a possessed mob dies, its corpse rises again.
		ServerLivingEntityEvents.AFTER_DEATH.register(Possession::onDeath);

		LOGGER.info("Void Abilities loaded.");
	}
}
