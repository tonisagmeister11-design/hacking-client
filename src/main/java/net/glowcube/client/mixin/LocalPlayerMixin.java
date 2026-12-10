package net.glowcube.client.mixin;

import net.glowcube.client.core.Packets;
import net.glowcube.client.module.movement.NoSlow;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LocalPlayer.class})
public abstract class LocalPlayerMixin {
   @Inject(
      method = {"sendPosition"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void glowcube$lageMelden(CallbackInfo info) {
      if (Packets.sendMovement()) {
         info.cancel();
      }
   }

   @Inject(
      method = {"sendPosition"},
      at = {@At("TAIL")}
   )
   private void glowcube$lageGemeldet(CallbackInfo info) {
      Packets.afterMovement();
   }

   @Inject(
      method = {"move"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void glowcube$bewegen(MoverType art, Vec3 bewegung, CallbackInfo info) {
      if (Packets.blockClientMove()) {
         info.cancel();
      }
   }

   @Inject(
      method = {"modifyInput"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void glowcube$keinTempoverlust(Vec2 eingabe, CallbackInfoReturnable<Vec2> info) {
      LocalPlayer spieler = (LocalPlayer)(Object)this;
      if (NoSlow.beimBenutzen() && spieler.isUsingItem() && !spieler.isShiftKeyDown()) {
         Vec2 gebremst = (Vec2)info.getReturnValue();
         if (gebremst != null) {
            info.setReturnValue(gebremst.scale(5.0F));
         }
      }
   }
}
