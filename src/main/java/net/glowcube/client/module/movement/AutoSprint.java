package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.util.Movement;

public final class AutoSprint extends Module {
   public AutoSprint() {
      super("AutoSprint", "Immer sprinten", Category.MOVEMENT, 13);
   }

   @Override
   public void onTick() {
      if (Movement.forward() > 0.0 && !this.player().isUsingItem()) {
         this.player().setSprinting(true);
      }
   }

   @Override
   public void onDisable() {
      if (this.inGame()) {
         this.player().setSprinting(false);
      }
   }
}
