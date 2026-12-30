package dev.ultimates;

import dev.ultimates.net.FxPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

final class StormDragon extends Ability {
    private static final int BURST = 30, CIRCLE = 62, DIVE = 150, BEAM = 182, RISE = 222, END = 240;
    private static final int REBUILD = 250, DONE = 296;
    private static final int SEGMENTS = 26;
    private static final double SPACING = 1.7;

    private final Random random = new Random();
    private final Vec3 right;
    private final Vec3 cloudCenter;
    private final Vec3 hover;
    private final List<Prop> clouds = new ArrayList<>();
    private final List<Prop> body = new ArrayList<>();
    private final List<Prop> arcs = new ArrayList<>();
    private final List<Prop> beam = new ArrayList<>();
    private final List<Vec3> trail = new ArrayList<>();
    private final Map<Long, Integer> ground = new HashMap<>();
    private Prop head, orb;
    private Vec3 headPosition;
    private Vec3 headDirection;
    private Vec3 aimed;
    private Vec3 hit;

    StormDragon(ServerPlayer player) {
        super(player);
        this.right = new Vec3(-forward.z, 0, forward.x);
        this.cloudCenter = origin.add(forward.scale(14)).add(0, 34, 0);
        this.hover = origin.add(forward.scale(9)).add(right.scale(9)).add(0, 11, 0);
        this.aimed = forward;
        player.swing(InteractionHand.MAIN_HAND, true);
        fx(FxPayload.CAMERA, END, 20);
        fx(FxPayload.STORM, END, 0);
        sound(origin, "entity.lightning_bolt.thunder", 4, 0.6f);
    }

    @Override
    boolean tick() {
        age++;
        if (age == 1) spawnClouds();
        if (age < END) clouds();
        if (age > 8 && age < BURST + 20 && age % 9 == 0) strike();
        if (age == BURST) spawnDragon();
        if (age > BURST && age < END) dragon();
        if (age >= DIVE + 8 && age < RISE) beam();
        if (age == END) {
            remove(clouds);
            remove(body);
            remove(arcs);
            remove(beam);
            head.discard();
            orb.discard();
        }
        if (age > REBUILD) journal.restoreSome(Math.max(1, journal.size() / Math.max(1, DONE - age)));
        return age < DONE;
    }

    private void spawnClouds() {
        for (int i = 0; i < 14; i++) clouds.add(add(Prop.model(level, origin, "cloud", false)));
    }

    private void clouds() {
        if (age % 4 != 2) return;
        double grow = smooth(progress(age, 0, 30)) * (1 - smooth(progress(age, RISE + 6, END)));
        for (int i = 0; i < clouds.size(); i++) {
            double a = i * 2.4 + age * 0.008;
            double r = i == 0 ? 0 : 4 + i * 1.5;
            Vec3 at = cloudCenter.add(Math.cos(a) * r, (i % 3) * 1.2, Math.sin(a) * r);
            float size = (float) ((5 + (i % 4)) * grow);
            clouds.get(i).pose(at, new Quaternionf().rotationY((float) a),
                    new Vector3f(size, size * 0.45f, size), 4);
        }
    }

    private void strike() {
        double x = origin.x + forward.x * 16 + random.nextInt(25) - 12;
        double z = origin.z + forward.z * 16 + random.nextInt(25) - 12;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) return;
        bolt.setPos(x, surface(x, z), z);
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
        fx(FxPayload.SHAKE, 0, 0.5f);
    }

    private void spawnDragon() {
        head = add(Prop.model(level, origin, "dragon_head", true));
        for (int i = 0; i < SEGMENTS; i++) {
            String model = i == SEGMENTS - 1 ? "dragon_tail" : (i == 4 || i == 14) ? "dragon_legs" : "dragon_body";
            body.add(add(Prop.model(level, origin, model, true)));
        }
        for (int i = 0; i < 12; i++) arcs.add(add(Prop.model(level, origin, "arc", true)));
        orb = add(Prop.model(level, origin, "orb", true));
        // The body starts hidden above the cloud and follows the head out.
        for (int i = 80; i >= 0; i--) trail.add(cloudCenter.add(0, i * 0.8, 0));
        headPosition = cloudCenter;
        headDirection = new Vec3(0, -1, 0);
        fx(FxPayload.SHAKE, 0, 2.0f);
        sound(origin, "entity.ender_dragon.growl", 5, 0.6f);
    }

    private Vec3 orbit(int t) {
        double start = Math.atan2(forward.z, forward.x);
        double a = start + (t - CIRCLE) * 0.072;
        return origin.add(Math.cos(a) * 19, 13 + Math.sin(t * 0.11) * 3.5, Math.sin(a) * 19);
    }

    private static Vec3 bezier(Vec3 a, Vec3 b, Vec3 c, double u) {
        return a.lerp(b, u).lerp(b.lerp(c, u), u);
    }

    private Vec3 path(int t) {
        if (t < CIRCLE) {
            double u = progress(t, BURST, CIRCLE);
            return bezier(cloudCenter, cloudCenter.add(0, -26, 0), orbit(CIRCLE), u);
        }
        if (t < DIVE) return orbit(t);
        if (t < BEAM) {
            Vec3 high = origin.add(forward.scale(-6)).add(right.scale(12)).add(0, 30, 0);
            return bezier(orbit(DIVE), high, hover, smooth(progress(t, DIVE, BEAM)));
        }
        if (t < RISE) return hover.add(0, Math.sin(t * 0.2) * 0.8, 0);
        double u = progress(t, RISE, END);
        return bezier(hover, hover.add(forward.scale(14)), cloudCenter.add(0, 20, 0), u * u);
    }

    private static Quaternionf facing(Vec3 direction) {
        float yaw = (float) Math.atan2(direction.x, direction.z);
        float pitch = (float) -Math.asin(Math.max(-1, Math.min(1, direction.y)));
        return new Quaternionf().rotationY(yaw).rotateX(pitch);
    }

    private void dragon() {
        Vec3 next = path(age);
        if (next.distanceToSqr(headPosition) > 0.04) {
            headDirection = next.subtract(headPosition).normalize();
            trail.add(next);
            if (trail.size() > 200) trail.remove(0);
        }
        headPosition = next;
        if (age >= BEAM - 8 && age < RISE && hit != null) {
            headDirection = hit.subtract(headPosition).normalize();
        }
        if (age == CIRCLE || age == DIVE) sound(headPosition, "entity.ender_dragon.growl", 5, 0.7f);
        if (age % 14 == 0 && age < DIVE) sound(headPosition, "entity.ender_dragon.flap", 4, 0.6f);
        if (age % 2 != 0) return;

        float fade = (float) (1 - smooth(progress(age, END - 8, END)));
        head.pose(headPosition, facing(headDirection), 3.2f * fade, 2);

        Vec3 previous = headPosition;
        Vec3 walker = headPosition;
        int index = trail.size() - 1;
        for (int i = 0; i < body.size(); i++) {
            double need = SPACING;
            while (index >= 0) {
                double d = walker.distanceTo(trail.get(index));
                if (d >= need) {
                    walker = walker.lerp(trail.get(index), need / d);
                    break;
                }
                need -= d;
                walker = trail.get(index);
                index--;
            }
            Vec3 direction = previous.subtract(walker);
            if (direction.lengthSqr() > 1.0e-6) {
                float taper = 2.6f - 1.5f * i / body.size();
                body.get(i).pose(walker, facing(direction.normalize()), taper * fade, 2);
            }
            previous = walker;
        }
        // Lightning crackling around the body.
        for (Prop arc : arcs) {
            Vec3 near = trail.get(Math.max(0, trail.size() - 1 - random.nextInt(30)));
            Vec3 at = near.add(random.nextDouble() * 5 - 2.5, random.nextDouble() * 5 - 2.5,
                    random.nextDouble() * 5 - 2.5);
            Quaternionf turn = new Quaternionf().rotationXYZ(random.nextFloat() * 6, random.nextFloat() * 6, 0);
            arc.pose(at, turn, random.nextBoolean() ? 1.3f * fade : 0, 0);
        }
    }

    private void beam() {
        if (age == DIVE + 8) {
            for (int i = 0; i < 3; i++) beam.add(add(Prop.model(level, origin, i == 0 ? "beam_core" : "beam", true)));
            sound(hover, "entity.warden.sonic_charge", 5, 1.0f);
        }
        Vec3 mouth = headPosition.add(headDirection.scale(5));
        // The mouse steers the sweep; the beam also travels outwards on its own.
        Vec3 look = player.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() > 1.0e-4) aimed = aimed.lerp(look.normalize(), 0.2).normalize();
        double reach = 8 + 30 * progress(age, BEAM, RISE);
        Vec3 target = origin.add(aimed.scale(reach));
        Vec3 point = new Vec3(target.x, ground(target.x, target.z) - 0.5, target.z);
        Vec3 previous = hit == null ? point : hit;
        hit = point;

        if (age < BEAM) {
            if (age % 2 == 0) orb.pose(mouth, new Quaternionf().rotationY(age * 0.4f),
                    (float) (3 * progress(age, DIVE + 8, BEAM)), 2);
            return;
        }
        Vec3 line = point.subtract(mouth);
        float length = (float) line.length();
        Vec3 middle = mouth.add(line.scale(0.5));
        float pulse = 1 + 0.2f * (float) Math.sin(age * 1.9);
        for (int i = 0; i < beam.size(); i++) {
            float width = i == 0 ? 1.1f * pulse : 1.9f * pulse;
            Quaternionf turn = facing(line.normalize()).rotateZ(age * 0.5f * i);
            beam.get(i).pose(middle, turn, new Vector3f(width, width, length / 3f), age == BEAM ? 0 : 1);
        }
        orb.pose(point.add(0, 1, 0), new Quaternionf().rotationY(age * 0.7f), 4 * pulse, 1);

        int steps = 1 + (int) previous.distanceTo(point);
        for (int i = 1; i <= steps; i++) carve(previous.lerp(point, i / (double) steps));
        for (LivingEntity e : victims(point, 4, 5)) {
            if (e instanceof ServerPlayer) continue;
            e.hurtServer(level, level.damageSources().lightningBolt(), 12);
        }
        fx(FxPayload.SHAKE, 0, 1.1f);
        if (age == BEAM) {
            fx(FxPayload.FLASH, 8, 0);
            sound(mouth, "entity.warden.sonic_boom", 5, 0.7f);
        }
        if (age % 5 == 0) sound(point, "entity.generic.explode", 3, 0.8f);
        if (age == RISE - 1) {
            remove(beam);
            orb.pose(point, new Quaternionf(), 0, 4);
        }
    }

    /** Surface height as it was before the beam started digging. */
    private int ground(double x, double z) {
        long key = BlockPos.asLong((int) Math.floor(x), 0, (int) Math.floor(z));
        return ground.computeIfAbsent(key, k -> surface(x, z));
    }

    private void carve(Vec3 at) {
        BlockPos middle = BlockPos.containing(at);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-3, -3, -3), middle.offset(3, 4, 3))) {
            double dx = pos.getX() + 0.5 - at.x, dy = pos.getY() + 0.5 - at.y, dz = pos.getZ() + 0.5 - at.z;
            if (dx * dx + dz * dz + (dy < 0 ? dy * dy : dy * dy * 0.35) > 7.5) continue;
            double px = pos.getX() + 0.5 - origin.x, pz = pos.getZ() + 0.5 - origin.z;
            if (px * px + pz * pz < 20) continue;
            ground(pos.getX(), pos.getZ());
            journal.take(pos);
        }
    }
}
