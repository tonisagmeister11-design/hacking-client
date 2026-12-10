package net.glowcube.client.module.hud;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import net.glowcube.client.hud.TextHudModul;
import net.minecraft.network.protocol.Packet;

public final class TpsHud extends TextHudModul {
   private static final DecimalFormat FORMAT = new DecimalFormat("0.0", DecimalFormatSymbols.getInstance(Locale.ROOT));
   private volatile long letztesPaket;
   private volatile double tps = 20.0;

   public TpsHud() {
      super("TPS", "Zeigt die Tickrate des Servers");
   }

   @Override
   public void onEnable() {
      this.letztesPaket = 0L;
      this.tps = 20.0;
   }

   @Override
   public boolean onPacketReceive(Packet<?> paket) {
      if (paket.getClass().getSimpleName().contains("SetTime")) {
         long jetzt = System.nanoTime();
         if (this.letztesPaket != 0L) {
            double sekunden = (jetzt - this.letztesPaket) / 1.0E9;
            if (sekunden > 0.0) {
               this.tps = Math.max(0.0, Math.min(20.0, 20.0 / sekunden));
            }
         }

         this.letztesPaket = jetzt;
      }

      return false;
   }

   @Override
   protected String text() {
      return FORMAT.format(this.tps) + " TPS";
   }
}
