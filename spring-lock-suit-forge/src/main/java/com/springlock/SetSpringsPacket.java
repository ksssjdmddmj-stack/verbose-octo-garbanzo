package com.springlock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: set which springs of the player's suit are unlocked. */
public class SetSpringsPacket {
	private final int mask;

	public SetSpringsPacket(int mask) {
		this.mask = mask;
	}

	public static void encode(SetSpringsPacket packet, FriendlyByteBuf buf) {
		buf.writeVarInt(packet.mask);
	}

	public static SetSpringsPacket decode(FriendlyByteBuf buf) {
		return new SetSpringsPacket(buf.readVarInt());
	}

	public static void handle(SetSpringsPacket packet, Supplier<NetworkEvent.Context> ctx) {
		ServerPlayer player = ctx.get().getSender();
		if (player == null) {
			return;
		}
		ItemStack suit = SpringSuitItem.findSuit(player);
		if (suit.isEmpty()) {
			return;
		}
		int before = SpringSuitItem.getMask(suit);
		int after = packet.mask & SpringSuitItem.ALL;
		if (before == after) {
			return;
		}
		SpringSuitItem.setMask(suit, after);

		boolean unlocking = Integer.bitCount(after) > Integer.bitCount(before);
		player.level().playSound(null, player.blockPosition(),
				unlocking ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE,
				SoundSource.PLAYERS, 1.0f, unlocking ? 0.7f : 1.1f);
		if (after == SpringSuitItem.ALL) {
			player.displayClientMessage(Component.literal("Every spring is unlocked. You are inside the suit.")
					.withStyle(ChatFormatting.RED), true);
		} else if (after == 0) {
			player.displayClientMessage(Component.literal("All springs locked.")
					.withStyle(ChatFormatting.GREEN), true);
		}
	}
}
