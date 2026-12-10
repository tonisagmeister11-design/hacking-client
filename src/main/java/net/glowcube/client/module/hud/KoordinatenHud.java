package net.glowcube.client.module.hud;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;

public final class KoordinatenHud extends HudModul {
   private static final String[] RICHTUNGEN = new String[]{"", "N", "NO", "O", "SO", "S", "SW", "W", "NW"};
   private final BooleanSetting kompakt = this.register(new BooleanSetting("Kompakt", "Alles in einer Zeile: XYZ 1, 2, 3", false));
   private final NumberSetting stellen = this.register(new NumberSetting("Nachkommastellen", "Wie genau die Koordinaten angezeigt werden", 0.0, 0.0, 3.0, 1.0));
   private final BooleanSetting hintergrund = this.register(new BooleanSetting("Hintergrund", "Dunkler Kasten hinter dem Text", true));
   private String fx = "0";
   private String fy = "0";
   private String fz = "0";
   private int richtung = 1;

   public KoordinatenHud() {
      super("Koordinaten", "Zeigt Position und Himmelsrichtung", false);
   }

   static int richtung(double gier) {
      gier %= 360.0;
      if (gier < 0.0) {
         gier += 360.0;
      }

      int[] grenzen = new int[]{0, 23, 68, 113, 158, 203, 248, 293, 338, 360};

      for (int i = 0; i < grenzen.length; i++) {
         int min = grenzen[i];
         int max = i + 1 >= grenzen.length ? grenzen[0] : grenzen[i + 1];
         if (gier >= min && gier < max) {
            return i >= 8 ? 1 : i + 1;
         }
      }

      return 0;
   }

   static String xRichtung(int r) {
      return switch (r) {
         case 2, 4 -> "+";
         case 3 -> "++";
         default -> "";
         case 6, 8 -> "-";
         case 7 -> "--";
      };
   }

   static String zRichtung(int r) {
      return switch (r) {
         case 1 -> "--";
         case 2, 8 -> "-";
         default -> "";
         case 4, 6 -> "+";
         case 5 -> "++";
      };
   }

   @Override
   public void vorbereiten() {
      if (mc.player != null) {
         StringBuilder muster = new StringBuilder("0");
         if (this.stellen.getInt() > 0) {
            muster.append('.').append("0".repeat(this.stellen.getInt()));
         }

         DecimalFormat format = new DecimalFormat(muster.toString(), DecimalFormatSymbols.getInstance(Locale.ROOT));
         format.setRoundingMode(RoundingMode.FLOOR);
         this.fx = format.format(mc.player.getX());
         this.fy = format.format(mc.player.getY());
         this.fz = format.format(mc.player.getZ());
         this.richtung = richtung(mc.player.getYRot() + 180.0F);
      }
   }

   private String zeile() {
      return "XYZ " + this.fx + ", " + this.fy + ", " + this.fz;
   }

   private float zahlenBreite(HudZeichner z) {
      return Math.max(z.breite("X " + this.fx), Math.max(z.breite("Y " + this.fy), z.breite("Z " + this.fz)));
   }

   @Override
   public float breite(HudZeichner z) {
      return this.kompakt.get() ? z.breite(this.zeile()) + 6 : Math.max(60.0F, this.zahlenBreite(z) + 6.0F) + 18.0F;
   }

   @Override
   public float hoehe() {
      return this.kompakt.get() ? 13.0F : 33.0F;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      if (this.hintergrund.get()) {
         z.rundRect(x, y, this.breite(z), this.hoehe(), 3.0F, -1726999520);
      }

      int erst = -12848940;
      int zweit = -854529;
      float tx = x + 3.0F;
      if (this.kompakt.get()) {
         z.text("XYZ ", tx, y + 3.0F, erst, true);
         z.text(this.fx + ", " + this.fy + ", " + this.fz, tx + z.breite("XYZ "), y + 3.0F, zweit, true);
      } else {
         String[] namen = new String[]{"X ", "Y ", "Z "};
         String[] werte = new String[]{this.fx, this.fy, this.fz};

         for (int i = 0; i < 3; i++) {
            float zy = y + 2.0F + i * 10;
            z.text(namen[i], tx, zy, erst, true);
            z.text(werte[i], tx + z.breite(namen[i]), zy, zweit, true);
         }

         float rx = x + Math.max(60.0F, this.zahlenBreite(z) + 6.0F);
         z.text(xRichtung(this.richtung), rx, y + 2.0F, zweit, true);
         z.text(RICHTUNGEN[this.richtung], rx, y + 12.0F, erst, true);
         z.text(zRichtung(this.richtung), rx, y + 22.0F, zweit, true);
      }
   }
}
