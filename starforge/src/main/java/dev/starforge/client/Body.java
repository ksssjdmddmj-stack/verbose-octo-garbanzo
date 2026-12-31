package dev.starforge.client;

import com.mojang.math.Transformation;
import dev.starforge.Form;
import dev.starforge.mixin.DisplayAccessor;
import dev.starforge.mixin.ItemDisplayAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The creature drawn over an invisible player. Its parts exist only on this client
 * and copy the player's position every tick, so they never trail behind.
 */
final class Body {
    private enum Move { STILL, SWING, WING, BOB }

    /** Joint position in blocks (x: player's right is negative, z: forward), and how it moves. */
    private record Part(String model, float x, float y, float z, Move move, float phase) {}

    private static final Part[][] PARTS = {
        { // Tollkeeper
            new Part("bell_body", 0, 0.75f, 0, Move.BOB, 0),
            new Part("bell_arm", -0.62f, 1.55f, 0, Move.SWING, 0),
            new Part("bell_arm", 0.62f, 1.55f, 0, Move.SWING, (float) Math.PI),
            new Part("bell_leg", -0.25f, 0.75f, 0, Move.SWING, (float) Math.PI),
            new Part("bell_leg", 0.25f, 0.75f, 0, Move.SWING, 0),
        },
        { // Inkwell
            new Part("ink_body", 0, 0.15f, 0, Move.BOB, 0),
            new Part("ink_brush", -0.45f, 0.8f, 0, Move.BOB, 2),
            new Part("ink_foot", -0.3f, 0.2f, 0, Move.SWING, 0),
            new Part("ink_foot", 0.3f, 0.2f, 0, Move.SWING, (float) Math.PI),
        },
        { // Duskmoth
            new Part("moth_body", 0, 0.9f, 0, Move.BOB, 0),
            new Part("moth_wing_right", -0.15f, 1.35f, -0.15f, Move.WING, -1),
            new Part("moth_wing_left", 0.15f, 1.35f, -0.15f, Move.WING, 1),
            new Part("moth_leg", -0.18f, 0.8f, 0, Move.SWING, 0),
            new Part("moth_leg", 0.18f, 0.8f, 0, Move.SWING, (float) Math.PI),
        },
        { // Hillshell
            new Part("shell_body", 0, 0.8f, 0, Move.BOB, 0),
            new Part("shell_head", 0, 1.0f, 0.75f, Move.BOB, 1),
            new Part("shell_leg", -0.5f, 0.6f, 0.4f, Move.SWING, 0),
            new Part("shell_leg", 0.5f, 0.6f, 0.4f, Move.SWING, (float) Math.PI),
            new Part("shell_leg", -0.5f, 0.6f, -0.5f, Move.SWING, (float) Math.PI),
            new Part("shell_leg", 0.5f, 0.6f, -0.5f, Move.SWING, 0),
        },
    };

    private static int nextId = -1_000_000;

    final Form form;
    private final ClientLevel level;
    private final Display.ItemDisplay[] entities;

    Body(ClientLevel level, Form form) {
        this.level = level;
        this.form = form;
        Part[] parts = PARTS[form.ordinal()];
        entities = new Display.ItemDisplay[parts.length];
        for (int i = 0; i < parts.length; i++) {
            Display.ItemDisplay display = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
            ItemStack stack = new ItemStack(Items.STICK);
            stack.set(DataComponents.ITEM_MODEL,
                    Identifier.fromNamespaceAndPath("starforge", parts[i].model()));
            ((ItemDisplayAccessor) display).sf$setItemStack(stack);
            display.setId(nextId--);
            entities[i] = display;
        }
    }

    void follow(Player player, int age, boolean fresh) {
        Part[] parts = PARTS[form.ordinal()];
        Minecraft mc = Minecraft.getInstance();
        // Hidden in first person so the body does not block the view.
        boolean hidden = player == mc.player && mc.options.getCameraType().isFirstPerson();
        float walk = player.walkAnimation.position();
        float stride = Math.min(1.0f, player.walkAnimation.speed());
        boolean airborne = !player.onGround();

        for (int i = 0; i < parts.length; i++) {
            Part part = parts[i];
            Display.ItemDisplay display = entities[i];
            // Previous position first, then current, so rendering blends between them.
            display.setPos(player.xo, player.yo, player.zo);
            display.setYRot(player.yBodyRotO);
            display.setOldPosAndRot();
            display.setPos(player.getX(), player.getY(), player.getZ());
            display.setYRot(player.yBodyRot);

            float x = part.x(), y = part.y(), z = part.z();
            Quaternionf turn = new Quaternionf();
            switch (part.move()) {
                case SWING -> turn.rotationX((float) Math.sin(walk * 0.66f + part.phase()) * 0.8f * stride);
                case WING -> {
                    float speed = airborne ? 0.9f : 0.25f;
                    float flap = (float) Math.sin(age * speed) * (airborne ? 0.7f : 0.3f) + 0.25f;
                    turn.rotationY(flap * part.phase());
                }
                case BOB -> y += (float) Math.sin(age * 0.15f + part.phase()) * 0.03f
                        + Math.abs((float) Math.sin(walk * 0.66f)) * 0.06f * stride;
                case STILL -> {}
            }
            DisplayAccessor access = (DisplayAccessor) display;
            access.sf$setDelay(-1);
            access.sf$setDelay(0);
            access.sf$setDuration(fresh ? 0 : 1);
            float size = hidden ? 0 : 1;
            access.sf$setTransformation(new Transformation(new Vector3f(x, y, z), turn,
                    new Vector3f(size, size, size), new Quaternionf()));
            if (fresh) level.addEntity(display);
        }
    }

    void remove() {
        for (Display.ItemDisplay display : entities) {
            level.removeEntity(display.getId(), Entity.RemovalReason.DISCARDED);
        }
    }

    boolean belongsTo(ClientLevel current) {
        return level == current;
    }
}
