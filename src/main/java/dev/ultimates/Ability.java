package dev.ultimates;

import dev.ultimates.net.FxPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

abstract class Ability {
    final ServerPlayer player;
    final ServerLevel level;
    final Journal journal;
    final Vec3 origin;
    final Vec3 forward;
    private final List<Prop> props = new ArrayList<>();
    int age;

    Ability(ServerPlayer player) {
        this.player = player;
        this.level = (ServerLevel) player.level();
        this.journal = new Journal(level);
        this.origin = player.position();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        this.forward = flat.lengthSqr() < 1.0e-4 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    /** Returns false when finished. */
    abstract boolean tick();

    boolean blocks(DamageSource source) {
        return false;
    }

    Prop add(Prop prop) {
        props.add(prop);
        return prop;
    }

    void remove(List<Prop> list) {
        list.forEach(Prop::discard);
        props.removeAll(list);
        list.clear();
    }

    void cleanup() {
        props.forEach(Prop::discard);
        props.clear();
        journal.restoreAll();
        Abilities.send(player, FxPayload.STOP, 0, 0);
    }

    void fx(int kind, int ticks, float value) {
        Abilities.send(player, kind, ticks, value);
    }

    void sound(Vec3 at, String name, float volume, float pitch) {
        SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(name));
        level.playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, volume, pitch);
    }

    int surface(double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (int) Math.floor(x), (int) Math.floor(z));
    }

    List<LivingEntity> victims(Vec3 center, double radius, double height) {
        AABB box = new AABB(center.x - radius, center.y - height, center.z - radius,
                center.x + radius, center.y + height, center.z + radius);
        return level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator());
    }

    static double smooth(double u) {
        u = Math.max(0, Math.min(1, u));
        return u * u * (3 - 2 * u);
    }

    static double progress(int age, int from, int to) {
        return Math.max(0, Math.min(1, (age - from) / (double) (to - from)));
    }
}
