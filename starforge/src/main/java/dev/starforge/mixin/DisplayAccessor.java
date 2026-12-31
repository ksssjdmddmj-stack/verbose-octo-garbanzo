package dev.starforge.mixin;

import com.mojang.math.Transformation;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface DisplayAccessor {
    @Invoker("setTransformation")
    void sf$setTransformation(Transformation transformation);

    @Invoker("setTransformationInterpolationDuration")
    void sf$setDuration(int ticks);

    @Invoker("setTransformationInterpolationDelay")
    void sf$setDelay(int ticks);

    @Invoker("setViewRange")
    void sf$setViewRange(float range);

    @Invoker("setBrightnessOverride")
    void sf$setBrightness(Brightness brightness);

    @Invoker("setBillboardConstraints")
    void sf$setBillboard(Display.BillboardConstraints constraints);
}
