package net.glowcube.client.hud;

import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.Module;

public final class HudAnzeigen {
   private static final float RAND = 6.0F;
   private static final float ABSTAND = 3.0F;

   private HudAnzeigen() {
   }

   public static void zeichnen(HudZeichner z, int bildBreite, int bildHoehe, float linksStart, float rechtsStart) {
      float links = linksStart;
      float rechts = rechtsStart;

      for (Module module : GlowCubeClient.modules().all()) {
         if (module instanceof HudModul anzeige && anzeige.isEnabled()) {
            try {
               anzeige.vorbereiten();
               if (anzeige.frei()) {
                  anzeige.zeichnenFrei(z, bildBreite, bildHoehe);
               } else {
                  float w = anzeige.breite(z);
                  float h = anzeige.hoehe();
                  if (!(h <= 0.0F)) {
                     if (anzeige.rechts()) {
                        anzeige.zeichnen(z, bildBreite - 6.0F - w, rechts);
                        rechts += h + 3.0F;
                     } else {
                        anzeige.zeichnen(z, 6.0F, links);
                        links += h + 3.0F;
                     }
                  }
               }
            } catch (Throwable var12) {
               anzeige.setEnabled(false);
               GlowCubeClient.LOGGER.warn("GlowCube: HUD-Anzeige {} abgeschaltet", anzeige.name(), var12);
            }
         }
      }
   }
}
