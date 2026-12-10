package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.util.Movement;

public final class BunnyHop extends Module {
   private final BooleanSetting sprint = this.register(new BooleanSetting("Sprint", "Beim Hoppeln automatisch sprinten", true));

   public BunnyHop() {
      super("BunnyHop", "Springt beim Laufen von selbst weiter", Category.MOVEMENT);
   }

   @Override
   public void onTick() {
      if (this.inGame()) {
         boolean bewegt = Movement.moving();
         if (bewegt && this.player().onGround() && !Movement.sneaking()) {
            if (this.sprint.get() && !this.player().isUsingItem()) {
               this.player().setSprinting(true);
            }

            this.player().setJumping(true);
         }
      }
   }

   @Override
   public void onDisable() {
      if (this.inGame()) {
         this.player().setJumping(false);
      }
   }
}
