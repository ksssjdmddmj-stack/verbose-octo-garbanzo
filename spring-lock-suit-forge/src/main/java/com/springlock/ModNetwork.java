package com.springlock;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
	private static final String PROTOCOL = "1";

	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
			new ResourceLocation(SpringLockMod.MOD_ID, "main"),
			() -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

	public static void register() {
		CHANNEL.messageBuilder(SetSpringsPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
				.encoder(SetSpringsPacket::encode)
				.decoder(SetSpringsPacket::decode)
				.consumerMainThread(SetSpringsPacket::handle)
				.add();
	}
}
