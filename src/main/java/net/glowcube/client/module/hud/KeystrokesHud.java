package net.glowcube.client.module.hud;

import java.util.Locale;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.glowcube.client.hud.KlickZaehler;
import net.glowcube.client.util.ColorUtil;
import net.minecraft.client.KeyMapping;

public final class KeystrokesHud extends HudModul {
   private static final int HINTERGRUND = 1677721600;
   private static final int HINTERGRUND_GEDRUECKT = 1694498815;
   private static final int TEXT = -1;
   private static final int TEXT_GEDRUECKT = -16777216;
   private static final float BLENDE_MS = 100.0F;
   private final BooleanSetting mausCps = this.register(new BooleanSetting("CPS in Maustasten", "Statt LMB/RMB die Klicks pro Sekunde zeigen", false));
   private final BooleanSetting leertaste = this.register(new BooleanSetting("Leertaste", "Den Balken fuer die Leertaste zeigen", true));
   private static final int[][] FELDER = new int[][]{
      {18, 0, 17, 17}, {0, 18, 17, 17}, {18, 18, 17, 17}, {36, 18, 17, 17}, {0, 36, 26, 17}, {27, 36, 26, 17}, {0, 54, 53, 7}
   };
   private final float[] stand = new float[FELDER.length];
   private long letzterFrame;

   public KeystrokesHud() {
      super("Keystrokes", "Zeigt WASD, Maustasten und Leertaste", false, Category.PVP_HUD);
   }

   private KeyMapping taste(int i) {
      return switch (i) {
         case 0 -> mc.options.keyUp;
         case 1 -> mc.options.keyLeft;
         case 2 -> mc.options.keyDown;
         case 3 -> mc.options.keyRight;
         case 4 -> mc.options.keyAttack;
         case 5 -> mc.options.keyUse;
         default -> mc.options.keyJump;
      };
   }

   private String beschriftung(int i) {
      if (i == 4) {
         return this.mausCps.get() ? KlickZaehler.links() + " CPS" : "LMB";
      } else if (i == 5) {
         return this.mausCps.get() ? KlickZaehler.rechts() + " CPS" : "RMB";
      } else {
         String name = this.taste(i).getTranslatedKeyMessage().getString();
         return (name.length() > 3 ? name.substring(0, 3) : name).toUpperCase(Locale.ROOT);
      }
   }

   @Override
   public void vorbereiten() {
      long jetzt = System.currentTimeMillis();
      float schritt = this.letzterFrame == 0L ? 1.0F : Math.min(1.0F, (float)(jetzt - this.letzterFrame) / 100.0F);
      this.letzterFrame = jetzt;

      for (int i = 0; i < FELDER.length; i++) {
         float ziel = this.taste(i).isDown() ? 1.0F : 0.0F;
         this.stand[i] = this.stand[i] < ziel ? Math.min(ziel, this.stand[i] + schritt) : Math.max(ziel, this.stand[i] - schritt);
      }
   }

   @Override
   public float breite(HudZeichner z) {
      return 53.0F;
   }

   @Override
   public float hoehe() {
      return this.leertaste.get() ? 61.0F : 53.0F;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      int anzahl = this.leertaste.get() ? FELDER.length : FELDER.length - 1;

      for (int i = 0; i < anzahl; i++) {
         int[] f = FELDER[i];
         float t = this.stand[i];
         float fx = x + f[0];
         float fy = y + f[1];
         z.rect(fx, fy, f[2], f[3], ColorUtil.lerp(1677721600, 1694498815, t));
         int schrift = ColorUtil.lerp(-1, -16777216, t);
         if (i == 6) {
            z.rect(fx + 4.0F, fy + 3.0F, f[2] - 8, 1.0F, schrift);
         } else {
            String text = this.beschriftung(i);
            z.text(text, fx + (f[2] - z.breite(text)) / 2.0F, fy + (f[3] - 8) / 2.0F + 1.0F, schrift, false);
         }
      }
   }
}
