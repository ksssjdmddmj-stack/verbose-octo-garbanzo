package dev.ultimates.client;

import dev.ultimates.net.FxPayload;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Client-side camera, shake, flash, storm darkening and cooldown display. */
public final class ClientFx {
    private static int age;
    private static int cameraTicks;
    private static float distance;
    private static float blend, lastBlend;
    private static float shake, lastShake;
    private static int flash;
    private static int storm;
    private static final int[] cooldown = new int[2];
    private static CameraType previous;

    private ClientFx() {}

    public static void receive(FxPayload fx) {
        Minecraft mc = Minecraft.getInstance();
        switch (fx.kind()) {
            case FxPayload.CAMERA -> {
                if (previous == null) previous = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                cameraTicks = fx.ticks();
                distance = fx.value();
            }
            case FxPayload.SHAKE -> shake = Math.max(shake, fx.value());
            case FxPayload.FLASH -> flash = fx.ticks();
            case FxPayload.STORM -> storm = fx.ticks();
            case FxPayload.COOLDOWN -> cooldown[(int) fx.value()] = fx.ticks();
            case FxPayload.STOP -> {
                cameraTicks = 0;
                storm = 0;
            }
            default -> {}
        }
    }

    static void tick(Minecraft mc) {
        if (mc.level == null) {
            reset(mc);
            return;
        }
        if (mc.isPaused()) return;
        age++;
        lastBlend = blend;
        lastShake = shake;
        if (cameraTicks > 0) {
            cameraTicks--;
            blend += (1 - blend) * 0.12f;
        } else {
            blend *= 0.85f;
            if (blend < 0.02f) {
                blend = 0;
                if (previous != null) {
                    mc.options.setCameraType(previous);
                    previous = null;
                }
            }
        }
        shake *= 0.86f;
        if (shake < 0.02f) shake = 0;
        if (flash > 0) flash--;
        if (storm > 0) storm--;
        for (int i = 0; i < cooldown.length; i++) if (cooldown[i] > 0) cooldown[i]--;
    }

    private static void reset(Minecraft mc) {
        cameraTicks = flash = storm = 0;
        blend = lastBlend = shake = lastShake = 0;
        cooldown[0] = cooldown[1] = 0;
        if (previous != null) {
            mc.options.setCameraType(previous);
            previous = null;
        }
    }

    static void hud(GuiGraphics graphics) {
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        if (storm > 0) {
            int alpha = Math.min(80, storm * 4);
            graphics.fill(0, 0, w, h, (alpha << 24) | 0x0A0F2A);
        }
        if (flash > 0) {
            int alpha = Math.min(255, flash * 24);
            graphics.fill(0, 0, w, h, (alpha << 24) | 0xFFFFFF);
        }
        Minecraft mc = Minecraft.getInstance();
        String[] keys = {"G World Flip", "H Storm Dragon"};
        for (int i = 0; i < 2; i++) {
            if (cooldown[i] <= 0) continue;
            String text = keys[i] + "  " + ((cooldown[i] + 19) / 20) + "s";
            graphics.drawString(mc.font, text, 6, h - 30 + i * 11, 0xFFFFFFFF, true);
        }
    }

    public static int age() { return age; }
    public static float distance() { return distance; }
    public static float blend(float partial) { return lastBlend + (blend - lastBlend) * partial; }
    public static float shake(float partial) { return lastShake + (shake - lastShake) * partial; }
}
