package com.springlock;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SpringLockMod.MOD_ID)
public class SpringLockMod {
	public static final String MOD_ID = "springlock";

	public SpringLockMod() {
		IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
		ModItems.ITEMS.register(bus);
		bus.addListener(this::commonSetup);
		bus.addListener(this::addToCreativeTab);
	}

	private void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(ModNetwork::register);
	}

	private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.COMBAT) {
			ModItems.ITEMS.getEntries().forEach(item -> event.accept(item.get()));
		}
	}
}
