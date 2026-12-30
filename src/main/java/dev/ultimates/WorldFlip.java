package dev.ultimates;

import dev.ultimates.net.FxPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class WorldFlip extends Ability {
    private static final int RADIUS = 8;
    private static final int MAX_PIECES = 1100;
    private static final int RIP = 50, FLIP = 80, HOLD = 110, SLAM = 165, IMPACT = 180, END = 240;
    private static final double LIFT = 14;

    private record Piece(Prop prop, Vec3 offset) {}

    private record Rider(LivingEntity entity, Vec3 offset, boolean noGravity, boolean noAi) {}

    private static final class Debris {
        Prop prop;
        Vec3 position, velocity;
    }

    private final Random random = new Random();
    private final Vec3 center;
    private final Vec3 pivot;
    private final Vector3f axis;
    private final List<Piece> pieces = new ArrayList<>();
    private final List<Rider> riders = new ArrayList<>();
    private final List<Prop> ring = new ArrayList<>();
    private final List<Prop> wave = new ArrayList<>();
    private final List<Prop> dust = new ArrayList<>();
    private final List<Debris> debris = new ArrayList<>();
    private final List<BlockState> samples = new ArrayList<>();
    private Prop hand;

    WorldFlip(ServerPlayer player) {
        super(player);
        this.center = aim();
        this.pivot = new Vec3(center.x, center.y - 1, center.z);
        this.axis = new Vector3f((float) forward.z, 0, (float) -forward.x).normalize();
        player.swing(InteractionHand.MAIN_HAND, true);
        fx(FxPayload.CAMERA, END, 16);
        sound(origin, "entity.warden.sonic_charge", 2, 0.7f);
    }

    /** The point under the crosshair, kept far enough away that the caster is not caught. */
    private Vec3 aim() {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(40));
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 point = hit.getType() == HitResult.Type.MISS ? origin.add(forward.scale(20)) : hit.getLocation();
        double dx = point.x - origin.x, dz = point.z - origin.z;
        double min = RADIUS + 4;
        if (dx * dx + dz * dz < min * min) point = origin.add(forward.scale(min));
        int y = surface(point.x, point.z);
        return new Vec3(Math.floor(point.x) + 0.5, y, Math.floor(point.z) + 0.5);
    }

    @Override
    boolean tick() {
        age++;
        hand();
        circle();
        if (age == RIP) rip();
        if (age > RIP && age < IMPACT) move();
        if (age >= FLIP + 10 && age < SLAM) deflect();
        if (age == IMPACT) impact();
        if (age > IMPACT) aftermath();
        return age < END;
    }

    private void hand() {
        Quaternionf turn = new Quaternionf().rotationY((float) Math.atan2(forward.x, forward.z));
        if (age == 1) hand = add(Prop.model(level, center, "hand", true));
        if (age == 3) hand.pose(center.add(0, 16, 0), turn, 4, 0);
        if (age == 8) hand.pose(center.add(0, 1, 0), turn, 4, 5);
        if (age == 13) {
            fx(FxPayload.SHAKE, 0, 1.2f);
            sound(center, "entity.generic.explode", 3, 0.6f);
            sound(center, "block.anvil.land", 2, 0.5f);
        }
        if (age == 24) hand.pose(center.add(0, 1, 0), turn, 0, 8);
    }

    private void circle() {
        int count = 40;
        if (age >= 16 && age < 46) {
            int target = (int) (count * progress(age, 16, 45));
            while (ring.size() < target) {
                double angle = Math.PI * 2 * ring.size() / count;
                double x = center.x + Math.cos(angle) * (RADIUS + 1);
                double z = center.z + Math.sin(angle) * (RADIUS + 1);
                Vec3 at = new Vec3(x, surface(x, z) + 0.15, z);
                Prop p = add(Prop.model(level, center, "ring", true));
                p.pose(at, new Quaternionf().rotationY((float) -angle), 1.0f, 0);
                ring.add(p);
                if (ring.size() % 8 == 0) sound(at, "block.beacon.activate", 1.5f, 1.4f);
            }
        }
        if (age == RIP + 4) remove(ring);
    }

    private void rip() {
        List<BlockPos> volume = new ArrayList<>();
        List<BlockPos> shown = new ArrayList<>();
        int cx = (int) Math.floor(center.x), cz = (int) Math.floor(center.z), cy = (int) center.y;
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz) / RADIUS;
                if (d > 1) continue;
                int depth = 2 + (int) Math.round((1 - d * d) * 3);
                for (int y = cy - depth; y <= cy + 9; y++) {
                    BlockPos pos = new BlockPos(cx + dx, y, cz + dz);
                    if (journal.canTake(pos, level.getBlockState(pos))) volume.add(pos);
                }
            }
        }
        // Only blocks with an exposed face need to be drawn.
        java.util.Set<BlockPos> inside = new java.util.HashSet<>(volume);
        for (BlockPos pos : volume) {
            for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                BlockPos next = pos.relative(side);
                if (!inside.contains(next) || !level.getBlockState(next).isSolidRender()) {
                    if (level.getBlockState(pos).getRenderShape() == RenderShape.MODEL) shown.add(pos);
                    break;
                }
            }
        }
        // If there are too many, drop an even spread of them.
        double keep = Math.min(1.0, MAX_PIECES / (double) Math.max(1, shown.size()));
        double budget = 0;
        for (BlockPos pos : shown) {
            budget += keep;
            if (budget < 1) continue;
            budget -= 1;
            BlockState state = level.getBlockState(pos);
            Vec3 corner = new Vec3(pos.getX(), pos.getY(), pos.getZ());
            pieces.add(new Piece(add(Prop.block(level, pivot, state, corner)), corner.subtract(pivot)));
            if (samples.size() < 80 && random.nextInt(8) == 0) samples.add(state);
        }
        for (LivingEntity e : victims(center, RADIUS, 10)) {
            double dx = e.getX() - center.x, dz = e.getZ() - center.z;
            if (dx * dx + dz * dz > RADIUS * RADIUS || e instanceof ServerPlayer) continue;
            boolean noAi = e instanceof Mob mob && mob.isNoAi();
            riders.add(new Rider(e, e.position().subtract(pivot), e.isNoGravity(), noAi));
            e.setNoGravity(true);
            if (e instanceof Mob mob) mob.setNoAi(true);
        }
        volume.forEach(journal::take);
        fx(FxPayload.SHAKE, 0, 1.5f);
        sound(center, "entity.warden.sonic_boom", 3, 0.6f);
        sound(center, "block.stone.break", 3, 0.5f);
    }

    /** Rotation angle and offset of the chunk at a given tick. */
    private double angle(int t) {
        if (t < FLIP) return 0;
        if (t < HOLD) return Math.PI * smooth(progress(t, FLIP, HOLD));
        if (t < SLAM) return Math.PI;
        double u = progress(t, SLAM, IMPACT);
        return Math.PI * (1 - u * u);
    }

    private Vec3 shift(int t) {
        double up = LIFT * (1 - Math.pow(1 - progress(t, RIP, FLIP), 3));
        double toward = smooth(progress(t, FLIP, HOLD));
        if (t >= SLAM) {
            double u = progress(t, SLAM, IMPACT);
            up = LIFT * (1 - u * u * u);
            toward = 1 - u * u;
        }
        Vec3 back = new Vec3(origin.x - center.x, 0, origin.z - center.z).scale(0.45 * toward);
        return back.add(0, up, 0);
    }

    private void move() {
        int step = age >= SLAM ? 2 : 3;
        boolean moving = age < HOLD || age >= SLAM;
        Quaternionf now = new Quaternionf().rotationAxis((float) angle(age), axis.x, axis.y, axis.z);
        for (Rider r : riders) {
            if (!r.entity.isAlive()) continue;
            Vector3f o = now.transform(new Vector3f((float) r.offset.x, (float) r.offset.y, (float) r.offset.z));
            Vec3 at = pivot.add(shift(age)).add(o.x, o.y, o.z);
            r.entity.teleportTo(at.x, at.y, at.z);
            r.entity.resetFallDistance();
        }
        if (!moving || (age - RIP - 1) % step != 0) return;
        // Aim at where the chunk will be when the client finishes interpolating.
        int target = Math.min(IMPACT, age + step);
        Quaternionf rotation = new Quaternionf().rotationAxis((float) angle(target), axis.x, axis.y, axis.z);
        Vec3 base = pivot.add(shift(target));
        for (Piece p : pieces) {
            Vector3f o = rotation.transform(
                    new Vector3f((float) p.offset.x, (float) p.offset.y, (float) p.offset.z));
            p.prop.pose(base.add(o.x, o.y, o.z), rotation, 1, step);
        }
        if (age == FLIP + 2) sound(center, "entity.ender_dragon.flap", 3, 0.5f);
    }

    /** Projectiles that reach the raised chunk are destroyed. */
    private void deflect() {
        Vec3 at = pivot.add(shift(age));
        AABB box = new AABB(at.x - RADIUS, at.y - 10, at.z - RADIUS, at.x + RADIUS, at.y + 6, at.z + RADIUS);
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box, q -> q.getOwner() != player)) {
            sound(p.position(), "block.stone.break", 1, 1.2f);
            p.discard();
        }
    }

    @Override
    boolean blocks(DamageSource source) {
        if (age < FLIP + 10 || age >= SLAM) return false;
        Vec3 from = source.getSourcePosition();
        // Anything attacking from the chunk's side of the caster is stopped.
        return from != null && from.subtract(player.position()).dot(center.subtract(origin)) > 0;
    }

    private void releaseRiders() {
        for (Rider r : riders) {
            r.entity.setNoGravity(r.noGravity);
            if (r.entity instanceof Mob mob) mob.setNoAi(r.noAi);
            r.entity.resetFallDistance();
        }
        riders.clear();
    }

    private void impact() {
        for (Piece p : pieces) p.prop.discard();
        pieces.clear();
        journal.restoreAll();
        for (Rider r : riders) {
            Vec3 at = pivot.add(r.offset);
            r.entity.teleportTo(at.x, at.y + 0.2, at.z);
        }
        releaseRiders();

        for (LivingEntity e : victims(center, RADIUS + 10, 8)) {
            if (e instanceof ServerPlayer) continue;
            Vec3 out = e.position().subtract(center).multiply(1, 0, 1).normalize();
            e.hurtServer(level, level.damageSources().magic(), 18);
            e.push(out.x * 1.6, 0.8, out.z * 1.6);
            e.hurtMarked = true;
        }

        for (int i = 0; i < 48; i++) wave.add(add(Prop.model(level, center, "shockwave", true)));
        for (int i = 0; i < 36; i++) dust.add(add(Prop.model(level, center, "dust", false).faceCamera()));
        for (int i = 0; i < 60 && !samples.isEmpty(); i++) {
            Debris d = new Debris();
            double a = random.nextDouble() * Math.PI * 2;
            double r = random.nextDouble() * RADIUS;
            d.position = center.add(Math.cos(a) * r, 0.5, Math.sin(a) * r);
            d.velocity = new Vec3(Math.cos(a) * (0.2 + random.nextDouble() * 0.5),
                    0.5 + random.nextDouble() * 0.7, Math.sin(a) * (0.2 + random.nextDouble() * 0.5));
            d.prop = add(Prop.block(level, center, samples.get(random.nextInt(samples.size())), d.position));
            debris.add(d);
        }
        fx(FxPayload.FLASH, 14, 0);
        fx(FxPayload.SHAKE, 0, 3.0f);
        sound(center, "entity.generic.explode", 4, 0.5f);
        sound(center, "entity.lightning_bolt.thunder", 4, 0.7f);
    }

    private void aftermath() {
        int since = age - IMPACT;
        if (since % 2 != 1) return;
        if (since <= 25) {
            double radius = 2 + since * 1.2;
            float height = (float) Math.max(0, 1.6 - since / 18.0);
            for (int i = 0; i < wave.size(); i++) {
                double a = Math.PI * 2 * i / wave.size();
                Vec3 at = center.add(Math.cos(a) * radius, 0.6, Math.sin(a) * radius);
                float width = (float) (radius * 0.14);
                wave.get(i).pose(at, new Quaternionf().rotationY((float) -a),
                        new Vector3f(1, height, width), 2);
            }
        } else if (!wave.isEmpty()) {
            remove(wave);
        }
        float size = (float) (since < 30 ? 2 + since * 0.15 : Math.max(0, 6.5 - (since - 30) * 0.25));
        for (int i = 0; i < dust.size(); i++) {
            double a = Math.PI * 2 * i / dust.size();
            double radius = RADIUS + Math.min(since, 40) * 0.3;
            Vec3 at = center.add(Math.cos(a) * radius, size * 0.4 + (i % 3), Math.sin(a) * radius);
            dust.get(i).pose(at, new Quaternionf(), size, 2);
        }
        for (Debris d : debris) {
            // Two ticks of motion per update.
            d.velocity = d.velocity.add(0, -0.12, 0);
            Vec3 next = d.position.add(d.velocity.scale(2));
            boolean landed = next.y <= surface(next.x, next.z) && d.velocity.y < 0;
            if (!landed) d.position = next;
            float scale = since > 35 ? Math.max(0, 0.7f - (since - 35) * 0.04f) : 0.7f;
            Quaternionf spin = new Quaternionf().rotationXYZ(since * 0.3f, since * 0.2f, 0);
            d.prop.pose(d.position, spin, scale, 2);
        }
    }

    @Override
    void cleanup() {
        releaseRiders();
        super.cleanup();
    }
}
