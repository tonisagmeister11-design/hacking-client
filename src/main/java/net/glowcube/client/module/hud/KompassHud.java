package net.glowcube.client.module.hud;

import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;

public final class KompassHud extends HudModul {
   private static final float BREITE = 140.0F;
   private static final float PIXEL_JE_GRAD = 1.2F;
   private static final String[] RICHTUNGEN = new String[]{"N", "NO", "O", "SO", "S", "SW", "W", "NW"};
   private final BooleanSetting grad = this.register(new BooleanSetting("Gradzahl", "Die Blickrichtung in Grad darunter schreiben", true));
   private float blick;

   public KompassHud() {
      super("Kompass", "Zeigt ein Kompassband mit Himmelsrichtungen", false);
   }

   @Override
   public void vorbereiten() {
      if (mc.player != null) {
         this.blick = ((mc.player.getYRot() + 180.0F) % 360.0F + 360.0F) % 360.0F;
      }
   }

   @Override
   public float breite(HudZeichner z) {
      return 140.0F;
   }

   @Override
   public float hoehe() {
      return this.grad.get() ? 24.0F : 14.0F;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      z.rundRect(x, y, 140.0F, 14.0F, 3.0F, -1726999520);
      float mitte = x + 70.0F;
      float halb = 58.333332F;
      int start = (int)Math.floor((this.blick - halb) / 15.0F) * 15;

      for (int winkel = start; winkel <= this.blick + halb; winkel += 15) {
         float px = mitte + (winkel - this.blick) * 1.2F;
         int norm = (winkel % 360 + 360) % 360;
         if (norm % 45 == 0) {
            String name = RICHTUNGEN[norm / 45];
            int farbe = norm % 90 == 0 ? -854529 : -7695444;
            float tx = px - z.breite(name) / 2.0F;
            if (tx >= x + 1.0F && tx + z.breite(name) <= x + 140.0F - 1.0F) {
               z.text(name, tx, y + 3.0F, farbe, true);
            }
         } else if (px >= x + 1.0F && px <= x + 140.0F - 2.0F) {
            z.rect(px, y + 5.0F, 1.0F, 4.0F, -11116939);
         }
      }

      z.rect(mitte, y, 1.0F, 2.0F, -12848940);
      z.rect(mitte, y + 12.0F, 1.0F, 2.0F, -12848940);
      if (this.grad.get()) {
         String text = Math.round(this.blick) % 360 + "°";
         z.text(text, mitte - z.breite(text) / 2.0F, y + 15.0F, -12848940, true);
      }
   }
}
