package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.Movement;
import net.minecraft.world.phys.Vec3;

public final class FastLadder extends Module {
   private final NumberSetting tempo = this.register(new NumberSetting("Tempo", "Steiggeschwindigkeit (0,12 = normal)", 0.35, 0.12, 0.8, 0.01));

   public FastLadder() {
      super("FastLadder", "Leitern schneller steigen", Category.MOVEMENT);
   }

   @Override
   public void onTick() {
      if (this.player().onClimbable()) {
         Vec3 v = this.player().getDeltaMovement();
         if (Movement.forward() > 0.0) {
            this.player().setDeltaMovement(v.x, this.tempo.get(), v.z);
         } else if (Movement.forward() < 0.0 || this.player().isShiftKeyDown()) {
            this.player().setDeltaMovement(v.x, -this.tempo.get(), v.z);
         }
      }
   }
}
