package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.Movement;
import net.minecraft.world.phys.Vec3;

public final class HighJump extends Module {
   private final NumberSetting hoehe = this.register(new NumberSetting("Hoehe", "Absprunggeschwindigkeit (0,42 = normal)", 0.7, 0.42, 2.0, 0.01));

   public HighJump() {
      super("HighJump", "Hoeher springen", Category.MOVEMENT);
   }

   @Override
   public void onTick() {
      if (this.player().onGround() && Movement.jumping()) {
         Vec3 v = this.player().getDeltaMovement();
         this.player().setDeltaMovement(v.x, this.hoehe.get(), v.z);
      }
   }
}
