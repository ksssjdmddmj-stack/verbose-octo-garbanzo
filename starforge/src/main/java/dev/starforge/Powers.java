package dev.starforge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntPredicate;

/** The eight powers. */
final class Powers {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** Something that lasts a while: run(age) returns false when done, then end() tidies up. */
    private static final class Task {
        final IntPredicate run;
        final Runnable end;
        int age;

        Task(IntPredicate run, Runnable end) {
            this.run = run;
            this.end = end;
        }
    }

    private static final List<Task> TASKS = new ArrayList<>();

    private Powers() {}

    static void tick() {
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            if (!t.run.test(++t.age)) {
                t.end.run();
                it.remove();
            }
        }
    }

    static void stopAll() {
        TASKS.forEach(t -> t.end.run());
        TASKS.clear();
    }

    static void first(ServerPlayer player, Form form) {
        ServerLevel level = (ServerLevel) player.level();
        switch (form) {
            case TOLLKEEPER -> toll(level, player);
            case INKWELL -> pool(level, player, aim(level, player, 24), 120);
            case DUSKMOTH -> leap(level, player);
            case HILLSHELL -> shield(level, player);
        }
    }

    static void second(ServerPlayer player, Form form) {
        ServerLevel level = (ServerLevel) player.level();
        switch (form) {
            case TOLLKEEPER -> echo(level, player);
            case INKWELL -> dive(level, player);
            case DUSKMOTH -> flash(level, player);
            case HILLSHELL -> bridge(level, player);
        }
    }

    private static List<LivingEntity> near(ServerLevel level, ServerPlayer player, Vec3 at, double radius) {
        AABB box = new AABB(at, at).inflate(radius, radius * 0.6, radius);
        return level.getEntitiesOfClass(LivingEntity.class, box,
                e -> !(e instanceof ServerPlayer) && e.isAlive() && e.position().distanceTo(at) <= radius);
    }

    private static Vec3 aim(ServerLevel level, ServerPlayer player, double range) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? to : hit.getLocation();
    }

    /** A model that grows outwards and then disappears. */
    private static void burst(ServerLevel level, Vec3 at, String model, float size, int ticks) {
        Effect effect = new Effect(level, at, model);
        TASKS.add(new Task(age -> {
            if (age == 2) effect.pose(size, 1, 0.8f, ticks - 4);
            return age < ticks;
        }, effect::discard));
    }

    private static void toll(ServerLevel level, ServerPlayer player) {
        Vec3 at = player.position();
        burst(level, at.add(0, 0.3, 0), "toll_ring", 16, 14);
        burst(level, at.add(0, 1.1, 0), "toll_ring", 11, 18);
        for (LivingEntity e : near(level, player, at, 8)) {
            Vec3 out = e.position().subtract(at).multiply(1, 0, 1).normalize();
            e.hurtServer(level, level.damageSources().sonicBoom(player), 10);
            e.push(out.x * 1.4, 0.6, out.z * 1.4);
            e.hurtMarked = true;
        }
        Watch.sound(level, at, "block.bell.use", 3, 0.5f);
        Watch.sound(level, at, "entity.warden.sonic_boom", 1.5f, 1.2f);
    }

    private static void echo(ServerLevel level, ServerPlayer player) {
        Vec3 at = player.position();
        burst(level, at.add(0, 1.5, 0), "toll_ring", 40, 30);
        for (LivingEntity e : near(level, player, at, 32)) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false), player);
        }
        Watch.sound(level, at, "block.bell.resonate", 3, 1.0f);
    }

    private static void pool(ServerLevel level, ServerPlayer player, Vec3 at, int duration) {
        Effect splat = new Effect(level, at.add(0, 0.06, 0), "splat");
        Watch.sound(level, at, "entity.slime.squish", 2, 0.6f);
        TASKS.add(new Task(age -> {
            if (age == 2) splat.pose(7, 1, 1.0f, 6);
            if (age == duration - 8) splat.pose(0, 1, 2.0f, 8);
            if (age % 10 == 0) {
                for (LivingEntity e : near(level, player, at, 4)) {
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 3), player);
                    e.hurtServer(level, level.damageSources().magic(), 2);
                }
            }
            return age < duration;
        }, splat::discard));
    }

    private static void dive(ServerLevel level, ServerPlayer player) {
        Vec3 from = player.position();
        Vec3 look = player.getLookAngle();
        Vec3 target = aim(level, player, 24).subtract(look.scale(0.8));
        // Find the first spot at or above the target with room to stand.
        BlockPos pos = BlockPos.containing(target);
        for (int i = 0; i < 5; i++, pos = pos.above()) {
            if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
                pool(level, player, from, 60);
                player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                player.resetFallDistance();
                pool(level, player, player.position(), 60);
                return;
            }
        }
    }

    private static void leap(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * 1.1, 1.0, look.z * 1.1);
        player.hurtMarked = true;
        Watch.give(player, MobEffects.SLOW_FALLING, 140, 0);
        burst(level, player.position().add(0, 0.2, 0), "toll_ring", 6, 10);
        Watch.sound(level, player.position(), "entity.phantom.flap", 3, 0.8f);
    }

    private static void flash(ServerLevel level, ServerPlayer player) {
        Vec3 at = player.position().add(0, 1.4, 0);
        burst(level, at, "glow", 9, 10);
        for (LivingEntity e : near(level, player, player.position(), 10)) {
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 70, 9), player);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 3), player);
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 70, 0), player);
        }
        Watch.sound(level, at, "block.beacon.power_select", 3, 1.6f);
        Watch.sound(level, at, "entity.firework_rocket.blast", 3, 1.2f);
    }

    private static void shield(ServerLevel level, ServerPlayer player) {
        Watch.give(player, MobEffects.RESISTANCE, 120, 4);
        Watch.give(player, MobEffects.SLOWNESS, 120, 1);
        Effect[] plates = new Effect[6];
        for (int i = 0; i < plates.length; i++) plates[i] = new Effect(level, player.position(), "plate");
        Watch.sound(level, player.position(), "item.shield.block", 3, 0.6f);
        TASKS.add(new Task(age -> {
            for (int i = 0; i < plates.length; i++) {
                double a = age * 0.12 + Math.PI * 2 * i / plates.length;
                plates[i].move(player.position().add(Math.cos(a) * 1.8, 1.0, Math.sin(a) * 1.8));
                plates[i].pose(1.2f, 1.2f, (float) (Math.PI / 2 - a), 1);
            }
            return age < 120 && !player.isRemoved();
        }, () -> {
            for (Effect plate : plates) plate.discard();
        }));
    }

    private static void bridge(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1.0e-4) return;
        Vec3 forward = look.normalize();
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        Vec3 start = player.position();
        int y = (int) Math.floor(start.y - 0.5);
        List<BlockPos> placed = new ArrayList<>();
        Watch.sound(level, start, "block.moss.place", 3, 0.7f);
        TASKS.add(new Task(age -> {
            if (age <= 20) {
                for (int w = -1; w <= 1; w++) {
                    Vec3 at = start.add(forward.scale(age)).add(side.scale(w * 0.8));
                    BlockPos pos = BlockPos.containing(at.x, y, at.z);
                    if (level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, Blocks.MOSS_BLOCK.defaultBlockState(), FLAGS);
                        placed.add(pos);
                    }
                }
                if (age % 4 == 0) Watch.sound(level, start.add(forward.scale(age)), "block.moss.place", 2, 1.0f);
            }
            return age < 300;
        }, () -> {
            for (BlockPos pos : placed) {
                if (level.getBlockState(pos).is(Blocks.MOSS_BLOCK)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
                }
            }
        }));
    }
}
