package net.glowcube.client.module.player;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class AutoTool extends Module {
   public AutoTool() {
      super("AutoTool", "Bestes Werkzeug beim Abbauen", Category.PLAYER, 14);
   }

   @Override
   public void onTick() {
      if (mc.options.keyAttack.isDown()) {
         if (mc.hitResult instanceof BlockHitResult hit && mc.hitResult.getType() == Type.BLOCK) {
            BlockState state = this.level().getBlockState(hit.getBlockPos());
            int best = -1;
            float bestSpeed = 0.0F;

            for (int slot = 0; slot < 9; slot++) {
               ItemStack stack = this.player().getInventory().getItem(slot);
               float speed = stack.getDestroySpeed(state);
               if (speed > bestSpeed) {
                  bestSpeed = speed;
                  best = slot;
               }
            }

            if (best >= 0 && bestSpeed > this.player().getMainHandItem().getDestroySpeed(state)) {
               this.player().getInventory().setSelectedSlot(best);
            }
         }
      }
   }
}
