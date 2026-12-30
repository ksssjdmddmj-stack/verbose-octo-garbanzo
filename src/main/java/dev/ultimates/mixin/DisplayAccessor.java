package dev.ultimates.mixin;

import com.mojang.math.Transformation;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface DisplayAccessor {
    @Invoker("setTransformation")
    void ult$setTransformation(Transformation transformation);

    @Invoker("setTransformationInterpolationDuration")
    void ult$setDuration(int ticks);

    @Invoker("setTransformationInterpolationDelay")
    void ult$setDelay(int ticks);

    @Invoker("setViewRange")
    void ult$setViewRange(float range);

    @Invoker("setBrightnessOverride")
    void ult$setBrightness(Brightness brightness);

    @Invoker("setBillboardConstraints")
    void ult$setBillboard(Display.BillboardConstraints constraints);
}
