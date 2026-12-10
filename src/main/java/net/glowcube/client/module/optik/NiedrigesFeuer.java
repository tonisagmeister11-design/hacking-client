package net.glowcube.client.module.optik;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;

public final class NiedrigesFeuer extends Module {
   private static NiedrigesFeuer instanz;

   public NiedrigesFeuer() {
      super("Niedriges Feuer", "Das Feuer am Bildschirmrand verdeckt weniger Sicht", Category.OPTIK);
      instanz = this;
   }

   public static boolean aktiv() {
      return instanz != null && instanz.isEnabled();
   }
}
