package dev.starforge;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Who is transformed, for how long, and the recharge times. Server thread only. */
public final class Watch {
    private static final int DURATION = 60 * 20;
    private static final int RECHARGE = 10 * 20;
    private static final int POWER_COOLDOWN = 5 * 20;

    private static final class Session {
        ServerPlayer player;
        Form form;
        int left = DURATION;
        final long[] ready = new long[2];
    }

    private static final Map<UUID, Session> ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> RECHARGED_AT = new HashMap<>();
    private static long now;

    private Watch() {}

    static void act(ServerPlayer player, Net.Action action) {
        if (!player.isAlive() || player.isSpectator()) return;
        Session session = ACTIVE.get(player.getUUID());
        if (action.kind() == Net.Action.TRANSFORM) {
            if (action.form() < 0 || action.form() >= Form.values().length) return;
            Form form = Form.values()[action.form()];
            if (session != null) {
                if (session.form == form) {
                    revert(session);
                    ACTIVE.remove(player.getUUID());
                } else {
                    become(session, form);
                }
                return;
            }
            if (RECHARGED_AT.getOrDefault(player.getUUID(), 0L) > now) return;
            session = new Session();
            session.player = player;
            ACTIVE.put(player.getUUID(), session);
            become(session, form);
        } else if (session != null) {
            int slot = action.kind() == Net.Action.FIRST ? 0 : 1;
            if (session.ready[slot] > now) return;
            session.ready[slot] = now + POWER_COOLDOWN;
            if (slot == 0) Powers.first(player, session.form);
            else Powers.second(player, session.form);
        }
    }

    private static void become(Session session, Form form) {
        session.form = form;
        passives(session);
        broadcast(session.player, form.ordinal(), session.left);
        Vec3 at = session.player.position();
        sound((ServerLevel) session.player.level(), at, "block.beacon.activate", 1.5f, 1.3f);
        sound((ServerLevel) session.player.level(), at, "entity.player.levelup", 1.0f, 0.6f);
    }

    private static void revert(Session session) {
        RECHARGED_AT.put(session.player.getUUID(), now + RECHARGE);
        broadcast(session.player, -1, RECHARGE);
        sound((ServerLevel) session.player.level(), session.player.position(),
                "block.beacon.deactivate", 1.5f, 1.0f);
    }

    static void tick(MinecraftServer server) {
        now++;
        Iterator<Session> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            Session s = it.next();
            if (s.player.hasDisconnected() || s.player.isRemoved() || !s.player.isAlive()) {
                broadcast(s.player, -1, 0);
                it.remove();
                continue;
            }
            if (--s.left <= 0) {
                revert(s);
                it.remove();
                continue;
            }
            if (s.left % 10 == 0) passives(s);
            if (s.form == Form.DUSKMOTH && !s.player.onGround()) {
                give(s.player, MobEffects.SLOW_FALLING, 10, 0);
            }
            // Repeated so that players who join or come into range see the form.
            if (s.left % 40 == 0) broadcast(s.player, s.form.ordinal(), s.left);
        }
        Powers.tick();
        Effect.removeLeftovers();
    }

    /** Short effects, refreshed while transformed, so nothing is left behind afterwards. */
    private static void passives(Session s) {
        give(s.player, MobEffects.INVISIBILITY, 25, 0);
        switch (s.form) {
            case TOLLKEEPER -> give(s.player, MobEffects.STRENGTH, 25, 1);
            case INKWELL -> give(s.player, MobEffects.SPEED, 25, 1);
            case DUSKMOTH -> give(s.player, MobEffects.JUMP_BOOST, 25, 1);
            case HILLSHELL -> give(s.player, MobEffects.RESISTANCE, 25, 1);
        }
    }

    static void give(ServerPlayer player, Holder<MobEffect> effect, int ticks, int level) {
        player.addEffect(new MobEffectInstance(effect, ticks, level, false, false, false));
    }

    static void sound(ServerLevel level, Vec3 at, String name, float volume, float pitch) {
        SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(name));
        level.playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, volume, pitch);
    }

    private static void broadcast(ServerPlayer subject, int form, int ticks) {
        Net.State state = new Net.State(subject.getId(), form, ticks);
        for (ServerPlayer viewer : ((ServerLevel) subject.level()).players()) {
            ServerPlayNetworking.send(viewer, state);
        }
    }

    static void stopAll() {
        ACTIVE.clear();
        RECHARGED_AT.clear();
        Powers.stopAll();
    }
}
