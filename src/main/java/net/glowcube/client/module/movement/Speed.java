package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.Movement;
import net.minecraft.world.phys.Vec3;

public final class Speed extends Module {
   private final NumberSetting factor = this.register(new NumberSetting("Factor", "Vielfaches der normalen Laufgeschwindigkeit", 2.0, 1.1, 6.0, 0.1));
   private final BooleanSetting onlyOnGround = this.register(new BooleanSetting("Ground", "Nur am Boden - in der Luft faellt es sofort auf", true));

   public Speed() {
      super("Speed", "Schneller laufen", Category.MOVEMENT, 10);
   }

   @Override
   public void onTick() {
      if (Movement.moving()) {
         if (!this.onlyOnGround.get() || this.player().onGround()) {
            Vec3 push = Movement.direction(this.player(), 0.13 * this.factor.get());
            Vec3 current = this.player().getDeltaMovement();
            this.player().setDeltaMovement(push.x, current.y, push.z);
         }
      }
   }

   @Override
   public String hudSuffix() {
      return this.factor.display() + "x";
   }
}
