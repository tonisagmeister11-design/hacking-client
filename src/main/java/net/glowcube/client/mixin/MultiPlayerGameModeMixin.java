package net.glowcube.client.mixin;

import net.glowcube.client.core.Interactions;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({MultiPlayerGameMode.class})
public abstract class MultiPlayerGameModeMixin {
   @Inject(
      method = {"startDestroyBlock"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void glowcube$abbauen(BlockPos pos, Direction seite, CallbackInfoReturnable<Boolean> info) {
      if (Interactions.blockBreak(pos)) {
         info.setReturnValue(false);
      }
   }

   @Inject(
      method = {"useItemOn"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void glowcube$blockKlicken(LocalPlayer spieler, InteractionHand hand, BlockHitResult treffer, CallbackInfoReturnable<InteractionResult> info) {
      if (Interactions.blockUse(treffer, hand)) {
         info.setReturnValue(InteractionResult.FAIL);
      }
   }

   @Inject(
      method = {"attack"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void glowcube$schlagen(Player spieler, Entity ziel, CallbackInfo info) {
      if (Interactions.entityAttack(ziel)) {
         info.cancel();
      }
   }
}
