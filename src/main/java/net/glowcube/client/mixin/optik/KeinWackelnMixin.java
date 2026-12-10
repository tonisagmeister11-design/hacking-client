package net.glowcube.client.mixin.optik;

import net.glowcube.client.module.optik.KeinWackeln;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public abstract class KeinWackelnMixin {
   @Inject(
      method = {"bobHurt"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void glowcube$keinWackeln(CallbackInfo ci) {
      if (KeinWackeln.aktiv()) {
         ci.cancel();
      }
   }
}
