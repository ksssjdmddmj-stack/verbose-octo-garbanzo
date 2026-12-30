package dev.ultimates;

import com.mojang.math.Transformation;
import dev.ultimates.mixin.BlockDisplayAccessor;
import dev.ultimates.mixin.DisplayAccessor;
import dev.ultimates.mixin.ItemDisplayAccessor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A display entity that never moves from its anchor. All motion is in its
 * transformation, which the client interpolates, so movement stays smooth.
 */
final class Prop {
    private static final String MARK = "ultimates_fx";
    private static final Set<Entity> LIVE = new HashSet<>();
    private static final List<Entity> LEFTOVERS = new ArrayList<>();

    private final Display entity;
    private final Vec3 anchor;

    private Prop(Display entity, Vec3 anchor) {
        this.entity = entity;
        this.anchor = anchor;
    }

    /** A custom model. Hidden (zero scale) until posed. */
    static Prop model(ServerLevel level, Vec3 anchor, String model, boolean glow) {
        Display.ItemDisplay display = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
        ItemStack stack = new ItemStack(Items.STICK);
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("ultimates", model));
        ((ItemDisplayAccessor) display).ult$setItemStack(stack);
        Prop prop = new Prop(display, anchor);
        prop.apply(new Vector3f(), new Quaternionf(), new Vector3f(), 0);
        prop.spawn(level, glow ? new Brightness(15, 15) : new Brightness(7, 12));
        return prop;
    }

    /** A copy of a block, with its minimum corner at the given position. */
    static Prop block(ServerLevel level, Vec3 anchor, BlockState state, Vec3 corner) {
        Display.BlockDisplay display = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
        ((BlockDisplayAccessor) display).ult$setBlockState(state);
        Prop prop = new Prop(display, anchor);
        prop.pose(corner, new Quaternionf(), 1, 0);
        prop.spawn(level, new Brightness(7, 13));
        return prop;
    }

    private void spawn(ServerLevel level, Brightness brightness) {
        DisplayAccessor access = (DisplayAccessor) entity;
        access.ult$setBrightness(brightness);
        access.ult$setViewRange(4.0f);
        entity.setPos(anchor.x, anchor.y, anchor.z);
        entity.setCustomName(Component.literal(MARK));
        LIVE.add(entity);
        level.addFreshEntity(entity);
    }

    Prop faceCamera() {
        ((DisplayAccessor) entity).ult$setBillboard(Display.BillboardConstraints.CENTER);
        return this;
    }

    void pose(Vec3 at, Quaternionf rotation, float scale, int ticks) {
        pose(at, rotation, new Vector3f(scale, scale, scale), ticks);
    }

    void pose(Vec3 at, Quaternionf rotation, Vector3f scale, int ticks) {
        Vector3f offset = new Vector3f((float) (at.x - anchor.x), (float) (at.y - anchor.y),
                (float) (at.z - anchor.z));
        apply(offset, rotation, scale, ticks);
    }

    private void apply(Vector3f offset, Quaternionf rotation, Vector3f scale, int ticks) {
        DisplayAccessor access = (DisplayAccessor) entity;
        // Toggling the delay forces it to resync, which restarts interpolation on the client.
        access.ult$setDelay(-1);
        access.ult$setDelay(0);
        access.ult$setDuration(ticks);
        access.ult$setTransformation(new Transformation(offset, new Quaternionf(rotation),
                new Vector3f(scale), new Quaternionf()));
    }

    void discard() {
        LIVE.remove(entity);
        entity.discard();
    }

    /** Removes props saved into the world by a crash. */
    static void checkLeftover(Entity e) {
        if (e instanceof Display && !LIVE.contains(e) && e.getCustomName() != null
                && MARK.equals(e.getCustomName().getString())) {
            LEFTOVERS.add(e);
        }
    }

    static void removeLeftovers() {
        LEFTOVERS.forEach(Entity::discard);
        LEFTOVERS.clear();
    }
}
