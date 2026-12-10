package net.glowcube.client.module.extras;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.extras.Weihnachten;

/**
 * Schaltet das eingebaute Christmas Pack (by Futureazoo) an oder aus.
 * Laedt die Ressourcen genauso neu wie der Ressourcenpaket-Bildschirm - kein Neustart.
 */
public final class ChristmasPack extends Module {
   private static ChristmasPack instanz;

   public ChristmasPack() {
      super("Christmas Pack", "Weihnachtliches Texture Pack (by Futureazoo) - wird ohne Neustart geladen", Category.EXTRAS);
      instanz = this;
   }

   @Override
   public void onEnable() {
      Weihnachten.setzen(true);
   }

   @Override
   public void onDisable() {
      Weihnachten.setzen(false);
   }

   /** Haelt den Schalter im Einklang, falls das Paket im Ressourcenpaket-Menue umgeschaltet wurde. */
   public static void abgleichen() {
      if (instanz != null) {
         Boolean aktiv = Weihnachten.ausgewaehlt();
         if (aktiv != null && aktiv != instanz.isEnabled()) {
            instanz.setEnabledSilently(aktiv);
         }
      }
   }
}
