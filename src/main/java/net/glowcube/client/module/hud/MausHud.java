package net.glowcube.client.module.hud;

import net.glowcube.client.core.Category;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;

public final class MausHud extends HudModul {
   private static final float GROESSE = 31.0F;
   private float letzteGier = Float.NaN;
   private float letzteNeigung;
   private float px;
   private float py;

   public MausHud() {
      super("Mausbewegung", "Zeigt, wie du die Maus gerade bewegst", false, Category.PVP_HUD);
   }

   @Override
   public void vorbereiten() {
      if (mc.player != null) {
         float gier = mc.player.getYRot();
         float neigung = mc.player.getXRot();
         if (!Float.isNaN(this.letzteGier)) {
            this.px = this.px + (gier - this.letzteGier) * 0.5F;
            this.py = this.py + (neigung - this.letzteNeigung) * 0.5F;
         }

         this.letzteGier = gier;
         this.letzteNeigung = neigung;
         float grenze = 13.5F;
         this.px = Math.max(-grenze, Math.min(grenze, this.px)) * 0.85F;
         this.py = Math.max(-grenze, Math.min(grenze, this.py)) * 0.85F;
      }
   }

   @Override
   public float breite(HudZeichner z) {
      return 31.0F;
   }

   @Override
   public float hoehe() {
      return 31.0F;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      z.rundRect(x, y, 31.0F, 31.0F, 3.0F, -1726999520);
      float mx = x + 15.5F;
      float my = y + 15.5F;
      z.rect(mx, y + 3.0F, 1.0F, 25.0F, 872415231);
      z.rect(x + 3.0F, my, 25.0F, 1.0F, 872415231);
      z.rect(mx + this.px - 1.0F, my + this.py - 1.0F, 3.0F, 3.0F, -12848940);
   }
}
