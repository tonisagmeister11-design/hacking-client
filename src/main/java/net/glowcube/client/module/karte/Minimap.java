package net.glowcube.client.module.karte;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.glowcube.client.karte.KartenZeichner;
import net.minecraft.client.Minecraft;

public final class Minimap extends HudModul {
   private final NumberSetting groesse = this.register(new NumberSetting("Groesse", "Kantenlaenge in Bildpunkten", 110.0, 60.0, 200.0, 5.0));
   private final NumberSetting massstab = this.register(
      new NumberSetting("Massstab", "Bloecke je Kartenpunkt - groesser zeigt mehr Umgebung", 1.0, 1.0, 4.0, 1.0)
   );
   private final NumberSetting zelle = this.register(new NumberSetting("Aufloesung", "Bildpunkte je Kartenpunkt - kleiner ist feiner", 2.0, 1.0, 4.0, 1.0));
   private final BooleanSetting spieler = this.register(new BooleanSetting("Spieler", "Andere Spieler zeigen", true));
   private final BooleanSetting monster = this.register(new BooleanSetting("Monster", "Monster zeigen", true));
   private final BooleanSetting tiere = this.register(new BooleanSetting("Tiere", "Tiere zeigen", false));
   private final BooleanSetting wegpunkte = this.register(new BooleanSetting("Wegpunkte", "Wegpunkte zeigen", true));
   private final BooleanSetting koordinaten = this.register(new BooleanSetting("Koordinaten", "Eigene Koordinaten unter der Karte", true));

   public Minimap() {
      super("Minimap", "Kleine Karte der Umgebung in der Ecke", true, Category.KARTE);
   }

   @Override
   public float breite(HudZeichner z) {
      return this.groesse.getInt() + 4;
   }

   @Override
   public float hoehe() {
      return this.groesse.getInt() + 4 + (this.koordinaten.get() ? 11 : 0);
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      int g = this.groesse.getInt();
      z.rundRect(x, y, g + 4, this.hoehe(), 4.0F, -871361504);
      KartenZeichner.zeichnen(
         z,
         x + 2.0F,
         y + 2.0F,
         g,
         g,
         this.zelle.getInt(),
         this.massstab.getInt(),
         new KartenZeichner.Inhalt(this.spieler.get(), this.monster.get(), this.tiere.get(), this.wegpunkte.get(), false)
      );
      if (this.koordinaten.get()) {
         Minecraft mc = Minecraft.getInstance();
         String text = mc.player.getBlockX() + ", " + mc.player.getBlockY() + ", " + mc.player.getBlockZ();
         z.text(text, x + (g + 4 - z.breite(text)) / 2.0F, y + g + 5.0F, -854529, true);
      }
   }
}
