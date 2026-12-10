package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.Ids;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;

public final class ElytraFly extends Module {
   private final ModeSetting modus = this.register(
      new ModeSetting("Modus", "Steuerung: freie Richtung, Boost: Schub in Blickrichtung", "Steuerung", "Steuerung", "Boost")
   );
   private final NumberSetting tempo = this.register(new NumberSetting("Tempo", "Bloecke je Tick", 1.5, 0.1, 5.0, 0.1));
   private final NumberSetting steigen = this.register(new NumberSetting("Steigen", "Bloecke je Tick hoch und runter", 1.0, 0.1, 3.0, 0.1));
   private final BooleanSetting autoStart = this.register(new BooleanSetting("Auto-Start", "Elytra oeffnen, sobald man faellt", true));

   public ElytraFly() {
      super("ElytraFly", "Elytra frei steuern und schweben", Category.MOVEMENT);
   }

   @Override
   public void onTick() {
      boolean elytra = Ids.item(this.player().getItemBySlot(EquipmentSlot.CHEST)).equals("elytra");
      if (!this.player().isFallFlying()) {
         if (this.autoStart.get()
            && elytra
            && !this.player().onGround()
            && !this.player().isInWater()
            && this.player().getDeltaMovement().y < -0.1
            && this.player().tryToStartFallFlying()) {
            this.player().connection.send(new ServerboundPlayerCommandPacket(this.player(), Action.START_FALL_FLYING));
         }
      } else {
         double rad = Math.toRadians(this.player().getYRot());
         double vx = -Math.sin(rad);
         double vz = Math.cos(rad);
         if (this.modus.is("Boost")) {
            if (mc.options.keyUp.isDown()) {
               Vec3 blick = this.player().getLookAngle();
               Vec3 neu = this.player().getDeltaMovement().add(blick.scale(0.08 * this.tempo.get()));
               double max = this.tempo.get() * 2.0;
               if (neu.length() > max) {
                  neu = neu.normalize().scale(max);
               }

               this.player().setDeltaMovement(neu);
            }
         } else {
            double dx = 0.0;
            double dz = 0.0;
            double dy = 0.0;
            if (mc.options.keyUp.isDown()) {
               dx += vx;
               dz += vz;
            }

            if (mc.options.keyDown.isDown()) {
               dx -= vx;
               dz -= vz;
            }

            if (mc.options.keyRight.isDown()) {
               dx -= vz;
               dz += vx;
            }

            if (mc.options.keyLeft.isDown()) {
               dx += vz;
               dz -= vx;
            }

            if (mc.options.keyJump.isDown()) {
               dy += this.steigen.get();
            }

            if (mc.options.keyShift.isDown()) {
               dy -= this.steigen.get();
            }

            double laenge = Math.sqrt(dx * dx + dz * dz);
            if (laenge > 0.0) {
               dx = dx / laenge * this.tempo.get();
               dz = dz / laenge * this.tempo.get();
            }

            this.player().setDeltaMovement(dx, dy, dz);
         }
      }
   }

   @Override
   public String hudSuffix() {
      return this.modus.get();
   }
}
