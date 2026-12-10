package net.glowcube.client.karte;

import net.glowcube.client.hud.HudZeichner;
import net.glowcube.client.module.karte.Wegpunkte;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;

public final class KartenZeichner {
   private KartenZeichner() {
   }

   public static void zeichnen(HudZeichner z, float x, float y, int breite, int hoehe, int zelle, int massstab, KartenZeichner.Inhalt inhalt) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         boolean hoehle = KartenSpeicher.unterDecke();
         KartenSpeicher.neuesBild(hoehle, mc.player.getBlockY());
         z.rect(x, y, breite, hoehe, -16052714);
         int spalten = breite / zelle;
         int zeilen = hoehe / zelle;
         double mx = mc.player.getX();
         double mz = mc.player.getZ();
         int startX = (int)Math.floor(mx) - spalten * massstab / 2;
         int startZ = (int)Math.floor(mz) - zeilen * massstab / 2;

         for (int zeile = 0; zeile < zeilen; zeile++) {
            int bz = startZ + zeile * massstab;
            int laufFarbe = -2;
            int laufStart = 0;

            for (int spalte = 0; spalte <= spalten; spalte++) {
               int farbe = spalte == spalten ? -3 : KartenSpeicher.farbe(startX + spalte * massstab, bz);
               if (farbe != laufFarbe) {
                  if (laufFarbe >= 0) {
                     z.rect(x + laufStart * zelle, y + zeile * zelle, (spalte - laufStart) * zelle, zelle, 0xFF000000 | laufFarbe);
                  }

                  laufFarbe = farbe;
                  laufStart = spalte;
               }
            }
         }

         double proBlock = (double)zelle / massstab;
         float mitteX = x + breite / 2.0F;
         float mitteY = y + hoehe / 2.0F;
         if (inhalt.wegpunkte()) {
            for (Wegpunkte.Punkt p : Wegpunkte.hier()) {
               float px = (float)(mitteX + (p.x() + 0.5 - mx) * proBlock);
               float py = (float)(mitteY + (p.z() + 0.5 - mz) * proBlock);
               px = Math.max(x + 2.0F, Math.min(x + breite - 3.0F, px));
               py = Math.max(y + 2.0F, Math.min(y + hoehe - 3.0F, py));
               int f = Wegpunkte.farbe(p.name());
               z.rect(px - 2.0F, py - 2.0F, 5.0F, 5.0F, -16777216);
               z.rect(px - 1.5F, py - 1.5F, 4.0F, 4.0F, f);
               if (inhalt.namen()) {
                  z.text(p.name(), px + 4.0F, py - 4.0F, f, true);
               }
            }
         }

         if (mc.level != null) {
            for (Entity wesen : mc.level.entitiesForRendering()) {
               if (wesen != mc.player && wesen instanceof LivingEntity) {
                  int farbe;
                  if (wesen instanceof Player) {
                     if (!inhalt.spieler()) {
                        continue;
                     }

                     farbe = -1;
                  } else if (wesen instanceof Monster) {
                     if (!inhalt.monster()) {
                        continue;
                     }

                     farbe = -46518;
                  } else {
                     if (!(wesen instanceof Animal) || !inhalt.tiere()) {
                        continue;
                     }

                     farbe = -9707382;
                  }

                  float px = (float)(mitteX + (wesen.getX() - mx) * proBlock);
                  float py = (float)(mitteY + (wesen.getZ() - mz) * proBlock);
                  if (!(px < x) && !(py < y) && !(px > x + breite - 2.0F) && !(py > y + hoehe - 2.0F)) {
                     z.rect(px - 1.0F, py - 1.0F, 3.0F, 3.0F, -16777216);
                     z.rect(px - 0.5F, py - 0.5F, 2.0F, 2.0F, farbe);
                     if (inhalt.namen() && wesen instanceof Player) {
                        z.text(wesen.getName().getString(), px + 3.0F, py - 4.0F, farbe, true);
                     }
                  }
               }
            }
         }

         double rad = Math.toRadians(mc.player.getYRot());
         float dx = (float)(-Math.sin(rad));
         float dz = (float)Math.cos(rad);
         z.rect(mitteX - 2.0F, mitteY - 2.0F, 5.0F, 5.0F, -16777216);
         z.rect(mitteX - 1.5F, mitteY - 1.5F, 4.0F, 4.0F, -12848940);

         for (int i = 1; i <= 3; i++) {
            z.rect(mitteX + dx * (2 + i * 2) - 1.0F, mitteY + dz * (2 + i * 2) - 1.0F, 2.0F, 2.0F, -1);
         }

         z.text("N", mitteX - z.breite("N") / 2.0F, y + 2.0F, -41107, true);
         if (hoehle) {
            z.text("Hoehle", x + 2.0F, y + hoehe - 10.0F, -5195576, true);
         }
      }
   }

   public record Inhalt(boolean spieler, boolean monster, boolean tiere, boolean wegpunkte, boolean namen) {
   }
}
