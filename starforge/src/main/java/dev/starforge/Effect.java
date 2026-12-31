package dev.starforge;

import com.mojang.math.Transformation;
import dev.starforge.mixin.DisplayAccessor;
import dev.starforge.mixin.ItemDisplayAccessor;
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
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A temporary custom model used by the powers. */
final class Effect {
    private static final String MARK = "starforge_fx";
    private static final Set<Entity> LIVE = new HashSet<>();
    private static final List<Entity> LEFTOVERS = new ArrayList<>();

    private final Display.ItemDisplay entity;

    Effect(ServerLevel level, Vec3 at, String model) {
        entity = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
        ItemStack stack = new ItemStack(Items.STICK);
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("starforge", model));
        ((ItemDisplayAccessor) entity).sf$setItemStack(stack);
        ((DisplayAccessor) entity).sf$setBrightness(new Brightness(15, 15));
        ((DisplayAccessor) entity).sf$setViewRange(3.0f);
        entity.setPos(at.x, at.y, at.z);
        entity.setCustomName(Component.literal(MARK));
        pose(0, 0, 0, 0);
        LIVE.add(entity);
        level.addFreshEntity(entity);
    }

    /** Scale and turn the model; the client smooths the change over the given ticks. */
    void pose(float width, float height, float turn, int ticks) {
        DisplayAccessor access = (DisplayAccessor) entity;
        access.sf$setDelay(-1);
        access.sf$setDelay(0);
        access.sf$setDuration(ticks);
        access.sf$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotationY(turn),
                new Vector3f(width, height, width), new Quaternionf()));
    }

    void move(Vec3 at) {
        entity.setPos(at.x, at.y, at.z);
    }

    void discard() {
        LIVE.remove(entity);
        entity.discard();
    }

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
