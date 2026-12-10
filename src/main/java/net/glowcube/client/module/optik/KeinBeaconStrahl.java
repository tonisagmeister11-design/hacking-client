package net.glowcube.client.module.optik;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;

public final class KeinBeaconStrahl extends Module {
   private static KeinBeaconStrahl instanz;

   public KeinBeaconStrahl() {
      super("Kein Beacon-Strahl", "Blendet die Strahlen von Leuchtfeuern aus", Category.OPTIK);
      instanz = this;
   }

   public static boolean aktiv() {
      return instanz != null && instanz.isEnabled();
   }
}
