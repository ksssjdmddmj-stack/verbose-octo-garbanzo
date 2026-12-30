package dev.ultimates;

import dev.ultimates.net.FxPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Active abilities and per-player cooldowns. All calls happen on the server thread. */
public final class Abilities {
    private static final int COOLDOWN = 15 * 20;
    private static final List<Ability> ACTIVE = new ArrayList<>();
    private static final Map<UUID, long[]> READY_AT = new HashMap<>();
    private static long now;

    private Abilities() {}

    static void cast(ServerPlayer player, int id) {
        if (id < 0 || id > 1 || player.isSpectator() || !player.isAlive()) return;
        for (Ability a : ACTIVE) {
            if (a.player.getUUID().equals(player.getUUID())) return;
        }
        long[] ready = READY_AT.computeIfAbsent(player.getUUID(), k -> new long[2]);
        if (ready[id] > now) return;
        ready[id] = now + COOLDOWN;
        send(player, FxPayload.COOLDOWN, COOLDOWN, id);
        ACTIVE.add(id == 0 ? new WorldFlip(player) : new StormDragon(player));
    }

    static void tick() {
        now++;
        Iterator<Ability> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Ability a = it.next();
            boolean gone = a.player.isRemoved() || !a.player.isAlive() || a.player.level() != a.level;
            boolean done;
            try {
                done = gone || !a.tick();
            } catch (RuntimeException e) {
                e.printStackTrace();
                done = true;
            }
            if (done) {
                a.cleanup();
                it.remove();
            }
        }
        Prop.removeLeftovers();
    }

    static void stopAll() {
        ACTIVE.forEach(Ability::cleanup);
        ACTIVE.clear();
        READY_AT.clear();
    }

    static boolean shielded(LivingEntity victim, DamageSource source) {
        for (Ability a : ACTIVE) {
            if (a.player == victim && a.blocks(source)) return true;
        }
        return false;
    }

    static void send(ServerPlayer player, int kind, int ticks, float value) {
        if (!player.hasDisconnected()) {
            ServerPlayNetworking.send(player, new FxPayload(kind, ticks, value));
        }
    }
}
