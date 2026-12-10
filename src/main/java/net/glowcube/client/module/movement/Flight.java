package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.Movement;
import net.minecraft.world.phys.Vec3;

public final class Flight extends Module {
   private final ModeSetting mode = this.register(new ModeSetting("Mode", "Wie geflogen wird", "Motion", "Motion", "Abilities"));
   private final NumberSetting speed = this.register(new NumberSetting("Speed", "Bloecke pro Tick", 0.6, 0.05, 3.0, 0.05));
   private final NumberSetting vertical = this.register(new NumberSetting("Vertical", "Steigen und Sinken", 0.5, 0.05, 3.0, 0.05));

   public Flight() {
      super("Flight", "Fliegen ohne Kreativmodus", Category.MOVEMENT, 9);
   }

   @Override
   public void onTick() {
      if (this.mode.is("Abilities")) {
         this.player().getAbilities().mayfly = true;
         this.player().getAbilities().flying = true;
         this.player().getAbilities().setFlyingSpeed(this.speed.getFloat() * 0.5F);
         this.player().resetFallDistance();
      } else {
         Vec3 horizontal = Movement.direction(this.player(), this.speed.get());
         double y = 0.0;
         if (Movement.jumping()) {
            y += this.vertical.get();
         }

         if (Movement.sneaking()) {
            y -= this.vertical.get();
         }

         this.player().setDeltaMovement(horizontal.x, y, horizontal.z);
         this.player().setOnGround(false);
         this.player().resetFallDistance();
      }
   }

   @Override
   public void onDisable() {
      if (this.inGame()) {
         if (!this.player().isCreative() && !this.player().isSpectator()) {
            this.player().getAbilities().mayfly = false;
            this.player().getAbilities().flying = false;
            this.player().getAbilities().setFlyingSpeed(0.05F);
         }
      }
   }

   @Override
   public String hudSuffix() {
      return this.mode.get();
   }
}
