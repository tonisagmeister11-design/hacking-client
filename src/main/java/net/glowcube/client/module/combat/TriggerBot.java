package net.glowcube.client.module.combat;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.render.Netz;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class TriggerBot extends Module {
   private final BooleanSetting cooldown = this.register(new BooleanSetting("Cooldown", "Auf die Waffenaufladung warten", true));
   private final BooleanSetting nurSpieler = this.register(new BooleanSetting("OnlyPlayers", "Nur Spieler treffen", false));

   public TriggerBot() {
      super("TriggerBot", "Schlaegt das Ziel unter dem Fadenkreuz", Category.COMBAT);
   }

   @Override
   public void onTick() {
      if (mc.hitResult instanceof EntityHitResult treffer) {
         if (treffer.getEntity() instanceof LivingEntity ziel && ziel != this.player()) {
            if (ziel.isAlive() && !ziel.isInvulnerable()) {
               if (!this.nurSpieler.get() || ziel instanceof Player) {
                  if (!this.cooldown.get() || !(this.player().getAttackStrengthScale(0.0F) < 1.0F)) {
                     mc.gameMode.attack(this.player(), ziel);
                     Netz.schwingen(InteractionHand.MAIN_HAND);
                     this.player().resetAttackStrengthTicker();
                  }
               }
            }
         }
      }
   }
}
