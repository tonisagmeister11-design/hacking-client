package net.glowcube.client.module.karte;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.glowcube.client.karte.KartenZeichner;
import net.minecraft.client.Minecraft;

public final class Weltkarte extends HudModul {
   private static final int TASTE_U = 24;
   private final NumberSetting massstab = this.register(
      new NumberSetting("Massstab", "Bloecke je Kartenpunkt - groesser zeigt mehr (nur so weit, wie geladen ist)", 2.0, 1.0, 8.0, 1.0)
   );
   private final NumberSetting zelle = this.register(new NumberSetting("Aufloesung", "Bildpunkte je Kartenpunkt", 2.0, 1.0, 4.0, 1.0));
   private final BooleanSetting monster = this.register(new BooleanSetting("Monster", "Monster zeigen", true));
   private final BooleanSetting tiere = this.register(new BooleanSetting("Tiere", "Tiere zeigen", true));

   public Weltkarte() {
      super("Weltkarte", "Grosse Karte ueber den ganzen Bildschirm (Taste U)", false, Category.KARTE);
      this.setKey(TASTE_U);
   }

   @Override
   public boolean frei() {
      return true;
   }

   @Override
   public float breite(HudZeichner z) {
      return 0.0F;
   }

   @Override
   public float hoehe() {
      return 0.0F;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
   }

   @Override
   public void zeichnenFrei(HudZeichner z, int bildBreite, int bildHoehe) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         int rand = 30;
         int w = bildBreite - 2 * rand;
         int h = bildHoehe - 2 * rand - 12;
         if (w >= 50 && h >= 50) {
            z.rundRect(rand - 4, rand - 16, w + 8, h + 32, 6.0F, -535817184);
            z.text("Weltkarte", rand, rand - 12, -12848940, true);
            String info = mc.player.getBlockX()
               + ", "
               + mc.player.getBlockY()
               + ", "
               + mc.player.getBlockZ()
               + "   Massstab 1:"
               + this.massstab.getInt()
               + "   U schliesst";
            z.text(info, rand + w - z.breite(info), rand - 12, -5195576, true);
            KartenZeichner.zeichnen(
               z,
               rand,
               rand,
               w,
               h,
               this.zelle.getInt(),
               this.massstab.getInt(),
               new KartenZeichner.Inhalt(true, this.monster.get(), this.tiere.get(), true, true)
            );
            z.text("Wegpunkte: /wp add <name>   Teleport: /wp tp <name>", rand, rand + h + 4, -7827296, true);
         }
      }
   }
}
