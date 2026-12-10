package net.glowcube.client.hud;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;

public abstract class TextHudModul extends HudModul {
   private static final float MIN_BREITE = 53.0F;
   private static final float HOEHE = 13.0F;
   private final BooleanSetting hintergrund = this.register(new BooleanSetting("Hintergrund", "Dunkler Kasten hinter dem Text", true));
   private final BooleanSetting schatten = this.register(new BooleanSetting("Schatten", "Text mit Schatten", true));
   private String text = "";

   protected TextHudModul(String name, String beschreibung) {
      super(name, beschreibung, false);
   }

   protected TextHudModul(String name, String beschreibung, boolean rechts) {
      super(name, beschreibung, rechts);
   }

   protected TextHudModul(String name, String beschreibung, Category kategorie) {
      super(name, beschreibung, false, kategorie);
   }

   protected abstract String text();

   @Override
   public void vorbereiten() {
      String neu = this.text();
      this.text = neu == null ? "" : neu;
   }

   @Override
   public float breite(HudZeichner z) {
      return Math.max(53.0F, (float)(z.breite(this.text) + 8));
   }

   @Override
   public float hoehe() {
      return this.text.isEmpty() ? 0.0F : 13.0F;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      float w = this.breite(z);
      if (this.hintergrund.get()) {
         z.rundRect(x, y, w, 13.0F, 3.0F, -1726999520);
      }

      z.text(this.text, x + (w - z.breite(this.text)) / 2.0F, y + 3.0F, -854529, this.schatten.get());
   }
}
