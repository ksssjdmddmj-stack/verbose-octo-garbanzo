package com.voidabilities;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(VoidAbilitiesMod.MOD_ID)
public class VoidAbilitiesMod {
	public static final String MOD_ID = "voidabilities";

	public VoidAbilitiesMod() {
		IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
		ModItems.ITEMS.register(bus);
		ModEntities.ENTITIES.register(bus);
		bus.addListener(VoidAbilitiesMod::addToCreativeTab);
	}

	private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
			event.accept(ModItems.VOID_SCEPTER);
		}
	}
}
