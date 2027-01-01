package com.springlock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Die inside the suit (springs unlocked) and you come back as the husk. */
@Mod.EventBusSubscriber(modid = SpringLockMod.MOD_ID)
public class SuitEvents {
	/** Players who died inside the suit and have not respawned yet. */
	private static final Set<UUID> RETURNING = new HashSet<>();

	@SubscribeEvent
	public static void onDeath(LivingDeathEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) {
			return;
		}
		ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
		if (chest.getItem() instanceof SpringSuitItem suit && suit.getType() == ArmorItem.Type.CHESTPLATE) {
			if (suit.isHusk() || SpringSuitItem.getMask(chest) != 0) {
				RETURNING.add(player.getUUID());
			}
		}
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
		if (event.isEndConquered() || !(event.getEntity() instanceof ServerPlayer player)) {
			return;
		}
		if (!RETURNING.remove(player.getUUID())) {
			return;
		}
		equip(player, EquipmentSlot.HEAD, ModItems.HUSK_HELMET);
		equip(player, EquipmentSlot.CHEST, ModItems.HUSK_CHESTPLATE);
		equip(player, EquipmentSlot.LEGS, ModItems.HUSK_LEGGINGS);
		equip(player, EquipmentSlot.FEET, ModItems.HUSK_BOOTS);
		player.sendSystemMessage(Component.literal("You come back. Something in the suit remembers you.")
				.withStyle(ChatFormatting.DARK_GREEN));
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		SpringSuitItem.clearState(event.getEntity().getUUID());
	}

	private static void equip(ServerPlayer player, EquipmentSlot slot, RegistryObject<Item> piece) {
		ItemStack husk = new ItemStack(piece.get());
		ItemStack current = player.getItemBySlot(slot);
		// A suit still worn (keepInventory) rots into the husk; other gear is left alone.
		if (current.isEmpty() || current.getItem() instanceof SpringSuitItem) {
			player.setItemSlot(slot, husk);
		} else if (!player.getInventory().add(husk)) {
			player.drop(husk, false);
		}
	}
}
