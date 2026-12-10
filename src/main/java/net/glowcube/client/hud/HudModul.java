package net.glowcube.client.hud;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.ModeSetting;

public abstract class HudModul extends Module {
   private final ModeSetting seite;

   protected HudModul(String name, String beschreibung, boolean rechts) {
      this(name, beschreibung, rechts, Category.HUD);
   }

   protected HudModul(String name, String beschreibung, boolean rechts, Category kategorie) {
      super(name, beschreibung, kategorie);
      this.seite = this.register(new ModeSetting("Seite", "An welchem Bildschirmrand die Anzeige steht", rechts ? "Rechts" : "Links", "Links", "Rechts"));
   }

   public boolean rechts() {
      return this.seite.is("Rechts");
   }

   public void vorbereiten() {
   }

   public abstract float breite(HudZeichner var1);

   public abstract float hoehe();

   public abstract void zeichnen(HudZeichner var1, float var2, float var3);

   public boolean frei() {
      return false;
   }

   public void zeichnenFrei(HudZeichner z, int bildBreite, int bildHoehe) {
   }
}
