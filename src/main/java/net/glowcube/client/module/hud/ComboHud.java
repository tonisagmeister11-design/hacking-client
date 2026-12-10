package net.glowcube.client.module.hud;

import net.glowcube.client.core.Category;
import net.glowcube.client.hud.TextHudModul;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class ComboHud extends TextHudModul {
   private LivingEntity ziel;
   private int anzahl;
   private long zeit;
   private int zielHurtVorher;
   private int eigenHurtVorher;

   public ComboHud() {
      super("Combo", "Zaehlt deine Treffer in Folge", Category.PVP_HUD);
   }

   @Override
   public boolean onEntityAttack(Entity getroffen) {
      if (getroffen instanceof LivingEntity lebend && lebend != this.ziel) {
         this.ziel = lebend;
         this.zielHurtVorher = lebend.hurtTime;
      }

      return false;
   }

   @Override
   public void onDisable() {
      this.ziel = null;
      this.anzahl = 0;
   }

   @Override
   public void onTick() {
      if (mc.player != null && mc.level != null) {
         int eigen = mc.player.hurtTime;
         if (eigen > this.eigenHurtVorher) {
            this.ziel = null;
            this.anzahl = 0;
         }

         this.eigenHurtVorher = eigen;
         if (this.ziel != null) {
            if (!this.ziel.isAlive()) {
               this.ziel = null;
            } else {
               int hurt = this.ziel.hurtTime;
               if (hurt > this.zielHurtVorher) {
                  this.anzahl++;
                  this.zeit = System.currentTimeMillis();
               }

               this.zielHurtVorher = hurt;
            }
         }
      }
   }

   @Override
   protected String text() {
      if (this.anzahl == 0) {
         return "Keine Treffer";
      } else if (this.zeit + 2000L < System.currentTimeMillis()) {
         this.anzahl = 0;
         return "0 Treffer";
      } else {
         return this.anzahl == 1 ? "1 Treffer" : this.anzahl + " Treffer";
      }
   }
}
