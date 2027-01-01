package com.voidabilities;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Rarity;

public class ModItems {
	public static final RegistryKey<Item> VOID_SCEPTER_KEY =
			RegistryKey.of(RegistryKeys.ITEM, VoidAbilitiesMod.id("void_scepter"));

	public static final Item VOID_SCEPTER = Registry.register(
			Registries.ITEM,
			VOID_SCEPTER_KEY,
			new VoidScepterItem(new Item.Settings()
					.registryKey(VOID_SCEPTER_KEY)
					.maxCount(1)
					.rarity(Rarity.EPIC)
					.fireproof()));

	public static void register() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(VOID_SCEPTER));
	}
}
