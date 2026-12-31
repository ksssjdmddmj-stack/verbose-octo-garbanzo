package dev.starforge.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.starforge.Form;
import dev.starforge.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class StarforgeClient implements ClientModInitializer {
    private static final class Shown {
        int form;
        int left;
        Body body;
    }

    private final Map<Integer, Shown> shown = new HashMap<>();
    private int selected;
    private int wheel;
    private int flash;
    private int ownForm = -1;
    private int ownLeft;
    private int recharge;
    private int age;
    private CameraType previousCamera;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("starforge", "main"));
        KeyMapping choose = key(category, "choose", GLFW.GLFW_KEY_R);
        KeyMapping transform = key(category, "transform", GLFW.GLFW_KEY_V);
        KeyMapping first = key(category, "power_one", GLFW.GLFW_KEY_B);
        KeyMapping second = key(category, "power_two", GLFW.GLFW_KEY_N);

        ClientPlayNetworking.registerGlobalReceiver(Net.State.TYPE, (state, context) -> receive(state));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (choose.consumeClick()) {
                if (wheel > 0) selected = (selected + 1) % Form.values().length;
                wheel = 60;
            }
            while (transform.consumeClick()) {
                send(mc, Net.Action.TRANSFORM);
                wheel = 0;
            }
            while (first.consumeClick()) send(mc, Net.Action.FIRST);
            while (second.consumeClick()) send(mc, Net.Action.SECOND);
            tick(mc);
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("starforge", "watch"),
                (graphics, delta) -> hud(graphics));
    }

    private static KeyMapping key(KeyMapping.Category category, String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.starforge." + name, InputConstants.Type.KEYSYM, code, category));
    }

    private void send(Minecraft mc, int kind) {
        if (mc.player != null) ClientPlayNetworking.send(new Net.Action(kind, selected));
    }

    private void receive(Net.State state) {
        Minecraft mc = Minecraft.getInstance();
        boolean own = mc.player != null && state.entityId() == mc.player.getId();
        if (own) {
            if (state.form() >= 0) {
                if (ownForm != state.form()) {
                    flash = 10;
                    if (previousCamera == null) previousCamera = mc.options.getCameraType();
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                }
                ownLeft = state.ticks();
            } else {
                if (ownForm >= 0) flash = 8;
                restoreCamera(mc);
                recharge = state.ticks();
            }
            ownForm = state.form();
        }
        if (state.form() < 0) {
            Shown old = shown.remove(state.entityId());
            if (old != null && old.body != null) old.body.remove();
            return;
        }
        Shown s = shown.computeIfAbsent(state.entityId(), id -> new Shown());
        s.form = state.form();
        s.left = state.ticks();
    }

    private void restoreCamera(Minecraft mc) {
        if (previousCamera != null) {
            mc.options.setCameraType(previousCamera);
            previousCamera = null;
        }
    }

    private void tick(Minecraft mc) {
        if (mc.level == null) {
            shown.clear();
            ownForm = -1;
            flash = wheel = ownLeft = recharge = 0;
            restoreCamera(mc);
            return;
        }
        if (mc.isPaused()) return;
        age++;
        if (wheel > 0) wheel--;
        if (flash > 0) flash--;
        if (ownLeft > 0) ownLeft--;
        if (recharge > 0) recharge--;

        Iterator<Map.Entry<Integer, Shown>> it = shown.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Shown> entry = it.next();
            Shown s = entry.getValue();
            Entity entity = mc.level.getEntity(entry.getKey());
            if (!(entity instanceof Player player) || --s.left <= 0) {
                if (s.body != null) s.body.remove();
                it.remove();
                continue;
            }
            Form form = Form.values()[s.form];
            if (s.body != null && (s.body.form != form || !s.body.belongsTo(mc.level))) {
                s.body.remove();
                s.body = null;
            }
            boolean fresh = s.body == null;
            if (fresh) s.body = new Body(mc.level, form);
            s.body.follow(player, age, fresh);
        }
    }

    private void hud(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        if (flash > 0) {
            graphics.fill(0, 0, w, h, (Math.min(220, flash * 22) << 24) | 0xFFD76A);
        }
        if (wheel > 0) {
            int cx = w / 2, cy = h / 2;
            int[][] spots = {{0, -56}, {76, 0}, {0, 56}, {-76, 0}};
            graphics.fill(cx - 18, cy - 18, cx + 18, cy + 18, 0xE02C1B52);
            graphics.renderItem(icon("cuff"), cx - 8, cy - 8);
            for (Form form : Form.values()) {
                int i = form.ordinal();
                int x = cx + spots[i][0], y = cy + spots[i][1];
                boolean on = i == selected;
                graphics.fill(x - 40, y - 22, x + 40, y + 22, on ? 0xFFF2B632 : 0xC02C1B52);
                graphics.fill(x - 38, y - 20, x + 38, y + 20, on ? 0xF05B3A9E : 0xE02C1B52);
                graphics.renderItem(icon("icon_" + form.name().toLowerCase(java.util.Locale.ROOT)), x - 8, y - 17);
                graphics.drawCenteredString(mc.font, form.title, x, y + 5, on ? 0xFFFFFFFF : form.color);
            }
        }
        if (ownForm >= 0) {
            Form form = Form.values()[ownForm];
            graphics.drawString(mc.font, form.title + "  " + ((ownLeft + 19) / 20) + "s", 6, h / 2, form.color, true);
            graphics.drawString(mc.font, "B  " + form.first, 6, h / 2 + 11, 0xFFFFFFFF, true);
            graphics.drawString(mc.font, "N  " + form.second, 6, h / 2 + 22, 0xFFFFFFFF, true);
        } else if (recharge > 0) {
            graphics.drawString(mc.font, "Watch recharging " + ((recharge + 19) / 20) + "s", 6, h / 2, 0xFFFF6060, true);
        }
    }

    private static ItemStack icon(String model) {
        ItemStack stack = new ItemStack(Items.STICK);
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("starforge", model));
        return stack;
    }
}
