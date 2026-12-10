package net.glowcube.client.mixin.optik;

import net.glowcube.client.module.optik.Freelook;
import net.glowcube.client.module.render.Freecam;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Entity.class})
public abstract class EntityDrehenMixin {
   @Inject(
      method = {"turn"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void glowcube$drehen(double dy, double dx, CallbackInfo ci) {
      if (Freecam.aktiv() && (Object)this == Minecraft.getInstance().player) {
         Freecam.drehen(dy, dx);
         ci.cancel();
      } else {
         if (Freelook.aktiv() && (Object)this == Minecraft.getInstance().getCameraEntity()) {
            Freelook.drehen(dy, dx);
            ci.cancel();
         }
      }
   }
}
