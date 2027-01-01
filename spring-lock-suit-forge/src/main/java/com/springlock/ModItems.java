package com.springlock;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
	public static final DeferredRegister<Item> ITEMS =
			DeferredRegister.create(ForgeRegistries.ITEMS, SpringLockMod.MOD_ID);

	public static final RegistryObject<Item> SPRING_LOCK_HELMET = piece("spring_lock_helmet", ModArmorMaterials.SPRING_LOCK, ArmorItem.Type.HELMET, false);
	public static final RegistryObject<Item> SPRING_LOCK_CHESTPLATE = piece("spring_lock_chestplate", ModArmorMaterials.SPRING_LOCK, ArmorItem.Type.CHESTPLATE, false);
	public static final RegistryObject<Item> SPRING_LOCK_LEGGINGS = piece("spring_lock_leggings", ModArmorMaterials.SPRING_LOCK, ArmorItem.Type.LEGGINGS, false);
	public static final RegistryObject<Item> SPRING_LOCK_BOOTS = piece("spring_lock_boots", ModArmorMaterials.SPRING_LOCK, ArmorItem.Type.BOOTS, false);

	public static final RegistryObject<Item> HUSK_HELMET = piece("husk_helmet", ModArmorMaterials.HUSK, ArmorItem.Type.HELMET, true);
	public static final RegistryObject<Item> HUSK_CHESTPLATE = piece("husk_chestplate", ModArmorMaterials.HUSK, ArmorItem.Type.CHESTPLATE, true);
	public static final RegistryObject<Item> HUSK_LEGGINGS = piece("husk_leggings", ModArmorMaterials.HUSK, ArmorItem.Type.LEGGINGS, true);
	public static final RegistryObject<Item> HUSK_BOOTS = piece("husk_boots", ModArmorMaterials.HUSK, ArmorItem.Type.BOOTS, true);

	private static RegistryObject<Item> piece(String name, ArmorMaterial material, ArmorItem.Type type, boolean husk) {
		return ITEMS.register(name, () -> new SpringSuitItem(material, type,
				new Item.Properties().stacksTo(1).rarity(husk ? Rarity.EPIC : Rarity.RARE), husk));
	}
}
