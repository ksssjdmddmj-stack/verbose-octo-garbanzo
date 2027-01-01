package com.springlock.client;

import com.springlock.ModNetwork;
import com.springlock.SetSpringsPacket;
import com.springlock.SpringSuitItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The pop-up with one button per spring, plus unlock-all / lock-all. */
public class SpringScreen extends Screen {
	private int mask;
	private final Button[] springButtons = new Button[SpringSuitItem.SPRING_COUNT];

	public SpringScreen(int mask) {
		super(Component.literal("Spring-Lock Suit"));
		this.mask = mask;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int top = this.height / 2 - 50;

		for (int i = 0; i < SpringSuitItem.SPRING_COUNT; i++) {
			final int index = i;
			int col = i % 4;
			int row = i / 4;
			springButtons[i] = Button.builder(label(i), button -> {
				mask ^= (1 << index);
				sendAndRefresh();
			}).bounds(cx - 106 + col * 54, top + row * 24, 50, 20).build();
			this.addRenderableWidget(springButtons[i]);
		}

		this.addRenderableWidget(Button.builder(Component.literal("Unlock all springs"), button -> {
			mask = SpringSuitItem.ALL;
			sendAndRefresh();
		}).bounds(cx - 106, top + 56, 104, 20).build());

		this.addRenderableWidget(Button.builder(Component.literal("Lock all springs"), button -> {
			mask = 0;
			sendAndRefresh();
		}).bounds(cx + 2, top + 56, 104, 20).build());

		this.addRenderableWidget(Button.builder(Component.literal("Close"), button -> this.onClose())
				.bounds(cx - 50, top + 84, 100, 20).build());
	}

	private Component label(int index) {
		boolean open = (mask & (1 << index)) != 0;
		return Component.literal("S" + (index + 1) + (open ? " OPEN" : " LOCK"))
				.withStyle(open ? ChatFormatting.RED : ChatFormatting.GREEN);
	}

	private void sendAndRefresh() {
		ModNetwork.CHANNEL.sendToServer(new SetSpringsPacket(mask));
		for (int i = 0; i < springButtons.length; i++) {
			springButtons[i].setMessage(label(i));
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.renderBackground(graphics);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 82, 0xFFFFFF);
		int open = Integer.bitCount(mask);
		String status;
		int color;
		if (open == 0) {
			status = "All springs locked.";
			color = 0x55FF55;
		} else if (mask == SpringSuitItem.ALL) {
			status = "Every spring unlocked. You are inside. Stay dry.";
			color = 0xFF5555;
		} else {
			status = open + "/" + SpringSuitItem.SPRING_COUNT + " springs unlocked. Stay dry.";
			color = 0xFFAA00;
		}
		graphics.drawCenteredString(this.font, status, this.width / 2, this.height / 2 - 68, color);
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
