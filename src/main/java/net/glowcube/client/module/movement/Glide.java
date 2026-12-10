package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.NumberSetting;
import net.minecraft.world.phys.Vec3;

public final class Glide extends Module {
   private final NumberSetting sinken = this.register(new NumberSetting("Sinken", "Wie schnell man hoechstens faellt", 0.1, 0.02, 0.5, 0.01));
   private final NumberSetting trift = this.register(new NumberSetting("Trift", "Wie stark die Vorwaertsbewegung getragen wird", 1.03, 1.0, 1.2, 0.01));

   public Glide() {
      super("Glide", "Sanft gleiten statt fallen", Category.MOVEMENT);
   }

   @Override
   public void onTick() {
      if (!this.player().onGround() && !this.player().isInWater() && !this.player().onClimbable()) {
         Vec3 v = this.player().getDeltaMovement();
         if (v.y < -this.sinken.get()) {
            this.player().setDeltaMovement(v.x * this.trift.get(), -this.sinken.get(), v.z * this.trift.get());
            this.player().fallDistance = 0.0;
         }
      }
   }
}
