package net.glowcube.client.module.hud;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.hud.TextHudModul;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class TempoHud extends TextHudModul {
   private static final DecimalFormat FORMAT = new DecimalFormat("#0.00", DecimalFormatSymbols.getInstance(Locale.ROOT));
   private final BooleanSetting waagerecht = this.register(new BooleanSetting("Nur waagerecht", "Fallen und Springen nicht mitzaehlen", true));

   public TempoHud() {
      super("Tempo", "Zeigt deine Geschwindigkeit in Bloecken pro Sekunde");
   }

   @Override
   protected String text() {
      if (mc.player == null) {
         return "4.35 BPS";
      } else {
         Entity wesen = (Entity)(mc.player.getVehicle() != null ? mc.player.getVehicle() : mc.player);
         Vec3 v = wesen.getDeltaMovement();
         if (this.waagerecht.get() || wesen.onGround() && v.y < 0.0) {
            v = new Vec3(v.x, 0.0, v.z);
         }

         return FORMAT.format(v.length() * 20.0) + " BPS";
      }
   }
}
