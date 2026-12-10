package net.glowcube.client.mixin.optik;

import net.glowcube.client.module.optik.Freelook;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({Camera.class})
public abstract class KameraMixin {
   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Redirect(
      method = {"alignWithEntity"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/Camera;setRotation(FF)V"
      )}
   )
   private void glowcube$freieKamera(Camera kamera, float gier, float neigung) {
      if (Freelook.aktiv()) {
         this.setRotation(Freelook.gier(), Freelook.neigung());
      } else {
         this.setRotation(gier, neigung);
      }
   }
}
