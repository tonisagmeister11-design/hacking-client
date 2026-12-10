package net.glowcube.client.mixin;

import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Fuer das Matrix-Schwert: die Setter der Display-Entities sind privat. */
@Mixin({Display.class})
public interface DisplayAccessor {
   @Invoker("setTransformation")
   void glowcube$setTransformation(Transformation transformation);

   @Invoker("setTransformationInterpolationDuration")
   void glowcube$setInterpolationDuration(int ticks);

   @Invoker("setTransformationInterpolationDelay")
   void glowcube$setInterpolationDelay(int ticks);

   @Invoker("setBillboardConstraints")
   void glowcube$setBillboard(Display.BillboardConstraints constraints);
}
