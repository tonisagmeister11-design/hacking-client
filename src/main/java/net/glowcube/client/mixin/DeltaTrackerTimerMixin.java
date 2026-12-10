package net.glowcube.client.mixin;

import net.glowcube.client.module.world.Timer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   targets = {"net.minecraft.client.DeltaTracker$Timer"}
)
public final class DeltaTrackerTimerMixin {
   private static float glowcube$uebertrag;

   @Inject(
      method = {"advanceGameTime(J)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void glowcube$beschleunigenNeu(long millis, CallbackInfoReturnable<Integer> info) {
      glowcube$anpassen(info);
   }

   private static void glowcube$anpassen(CallbackInfoReturnable<Integer> info) {
      float faktor = Timer.factor();
      if (faktor != 1.0F) {
         glowcube$uebertrag = glowcube$uebertrag + info.getReturnValueI() * faktor;
         int ticks = (int)glowcube$uebertrag;
         glowcube$uebertrag -= ticks;
         info.setReturnValue(ticks);
      }
   }
}
