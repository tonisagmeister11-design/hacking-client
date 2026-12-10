package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class Jesus extends Module {
   public Jesus() {
      super("Jesus", "Ueber Wasser laufen", Category.MOVEMENT);
   }

   @Override
   public void onTick() {
      if (!this.player().isShiftKeyDown()) {
         BlockPos fuesse = this.player().blockPosition();
         boolean wasser = !this.level().getFluidState(fuesse).isEmpty() || !this.level().getFluidState(fuesse.below()).isEmpty();
         if (wasser) {
            Vec3 v = this.player().getDeltaMovement();
            if (v.y <= 0.0) {
               this.player().setDeltaMovement(v.x, 0.0, v.z);
               this.player().setOnGround(true);
               this.player().fallDistance = 0.0;
            }
         }
      }
   }
}
