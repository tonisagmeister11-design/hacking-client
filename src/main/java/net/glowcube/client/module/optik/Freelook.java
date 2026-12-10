package net.glowcube.client.module.optik;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.render.Netz;
import net.minecraft.client.CameraType;

public final class Freelook extends Module {
   private static final int LINKE_ALT_TASTE = 342;
   private static Freelook instanz;
   private final ModeSetting modus = this.register(
      new ModeSetting("Modus", "Halten: nur solange die Taste gedrueckt ist. Umschalten: an und aus per Tastendruck", "Halten", "Halten", "Umschalten")
   );
   private final BooleanSetting umkehren = this.register(new BooleanSetting("Invertieren", "Maus hoch und runter umkehren", false));
   private boolean laeuft;
   private boolean perTaste;
   private float gier;
   private float neigung;
   private CameraType vorher;

   public Freelook() {
      super("Freelook", "Umsehen, ohne dass sich die Spielfigur mitdreht", Category.OPTIK, 226);
      instanz = this;
   }

   @Override
   public void onEnable() {
      if (mc.player != null) {
         this.gier = mc.player.getYRot();
         this.neigung = mc.player.getXRot();
         this.vorher = mc.options.getCameraType();
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         this.perTaste = this.hasKey() && Netz.tasteUnten(this.key());
         this.laeuft = true;
      }
   }

   @Override
   public void onDisable() {
      if (this.laeuft && this.vorher != null) {
         mc.options.setCameraType(this.vorher);
      }

      this.laeuft = false;
   }

   @Override
   public void onTick() {
      if (this.modus.is("Halten") && this.perTaste && !Netz.tasteUnten(this.key())) {
         this.setEnabled(false);
      }
   }

   public static boolean aktiv() {
      return instanz != null && instanz.laeuft && instanz.isEnabled();
   }

   public static void drehen(double dy, double dx) {
      Freelook f = instanz;
      float nachOben = (float)dx * 0.15F * (f.umkehren.get() ? -1 : 1);
      f.gier += (float)dy * 0.15F;
      f.neigung = Math.max(-90.0F, Math.min(90.0F, f.neigung + nachOben));
   }

   public static float gier() {
      return instanz.gier;
   }

   public static float neigung() {
      return instanz.neigung;
   }
}
