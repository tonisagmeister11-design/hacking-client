package net.glowcube.client.module.combat;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.Ids;
import net.glowcube.client.util.Ziele;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class AutoBlock extends Module {
   private final NumberSetting reichweite = this.register(new NumberSetting("Reichweite", "Ab welcher Naehe ein ausholender Gegner zaehlt", 4.5, 2.0, 8.0, 0.5));
   private final NumberSetting nachhalten = this.register(
      new NumberSetting("Nachhalten", "So viele Ticks bleibt das Schild nach der Gefahr oben", 6.0, 0.0, 20.0, 1.0)
   );
   private final BooleanSetting spieler = this.register(new BooleanSetting("Spieler", "Vor Spielern blocken", true));
   private final BooleanSetting monster = this.register(new BooleanSetting("Monster", "Vor Monstern blocken", true));
   private final BooleanSetting pfeile = this.register(new BooleanSetting("Geschosse", "Auch vor Pfeilen, Dreizacken und Feuerbaellen blocken", true));
   private boolean haelt;
   private int rest;

   public AutoBlock() {
      super("AutoBlock", "Hebt das Schild von selbst, wenn ein Treffer kommt", Category.COMBAT);
   }

   @Override
   public void onDisable() {
      this.loslassen();
   }

   @Override
   public void onTick() {
      if (!this.schildDa()) {
         this.loslassen();
      } else {
         if (this.gefahr()) {
            this.rest = this.nachhalten.getInt();
            if (!this.haelt) {
               mc.options.keyUse.setDown(true);
               this.haelt = true;
            }
         } else if (this.haelt && --this.rest <= 0) {
            this.loslassen();
         }
      }
   }

   private boolean schildDa() {
      return Ids.item(this.player().getOffhandItem()).equals("shield") || Ids.item(this.player().getMainHandItem()).equals("shield");
   }

   private boolean gefahr() {
      double r = this.reichweite.get();
      Vec3 brust = this.player().position().add(0.0, 1.0, 0.0);

      for (Entity wesen : this.level().entitiesForRendering()) {
         if (wesen != this.player()) {
            if (Ziele.taugt(wesen, this.spieler.get(), this.monster.get())) {
               LivingEntity lebend = (LivingEntity)wesen;
               if (Netz.holtAus(lebend) && lebend.distanceTo(this.player()) <= r) {
                  return true;
               }
            } else if (this.pfeile.get() && istGeschoss(wesen) && wesen.distanceTo(this.player()) < 12.0F) {
               Vec3 flug = wesen.getDeltaMovement();
               if (!(flug.lengthSqr() < 0.01)) {
                  Vec3 zuMir = brust.subtract(wesen.position()).normalize();
                  if (flug.normalize().dot(zuMir) > 0.92) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private static boolean istGeschoss(Entity wesen) {
      String id = Ids.wesen(wesen);
      return id.contains("arrow") || id.equals("trident") || id.contains("fireball") || id.equals("wind_charge") || id.equals("shulker_bullet");
   }

   private void loslassen() {
      if (this.haelt) {
         mc.options.keyUse.setDown(false);
         this.haelt = false;
      }
   }

   @Override
   public String hudSuffix() {
      return this.haelt ? "blockt" : null;
   }
}
