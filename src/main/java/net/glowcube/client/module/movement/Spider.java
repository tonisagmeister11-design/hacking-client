package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.Movement;
import net.minecraft.world.phys.Vec3;

public final class Spider extends Module {
   private final NumberSetting tempo = this.register(new NumberSetting("Tempo", "Wie schnell hochgeklettert wird", 0.2, 0.05, 0.6, 0.01));

   public Spider() {
      super("Spider", "An Waenden hochklettern", Category.MOVEMENT);
   }

   @Override
   public void onTick() {
      if (this.player().horizontalCollision && Movement.moving()) {
         Vec3 v = this.player().getDeltaMovement();
         this.player().setDeltaMovement(v.x, this.tempo.get(), v.z);
         this.player().fallDistance = 0.0;
      }
   }
}
