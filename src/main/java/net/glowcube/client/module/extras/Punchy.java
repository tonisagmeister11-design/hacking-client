package net.glowcube.client.module.extras;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.extras.PunchyScreen;
import net.glowcube.client.extras.PunchyVerwaltung;
import net.glowcube.client.render.Netz;

/**
 * Schaltet die Mod Punchy (First-Person-Animationen) ein oder aus.
 * Wird beim ersten Einschalten automatisch von Modrinth geladen; danach Neustart.
 */
public final class Punchy extends Module {
   private static Punchy instanz;

   public Punchy() {
      super("Punchy", "First-Person-Animationen (Mod von Modrinth) - wird automatisch geladen, danach Neustart", Category.EXTRAS);
      instanz = this;
   }

   @Override
   public void setEnabled(boolean wert) {
      // Bewusst nur bei echten Klicks/Tasten: der Ladescreen fuehrt durch Download und Neustart.
      if (wert != PunchyVerwaltung.sollAktiv()) {
         Netz.bildschirmSetzen(new PunchyScreen(Netz.bildschirm(), wert));
      }
      this.setEnabledSilently(wert);
   }

   @Override
   public String hudSuffix() {
      return PunchyVerwaltung.neustartNoetig() ? "Neustart" : null;
   }

   @Override
   public boolean bleibtNachWeltwechsel() {
      return true;
   }

   /** Schalter zeigt immer den echten Zustand (geladen bzw. fuer den Neustart geplant). */
   public static void abgleichen() {
      if (instanz != null && instanz.isEnabled() != PunchyVerwaltung.sollAktiv()) {
         instanz.setEnabledSilently(PunchyVerwaltung.sollAktiv());
      }
   }
}
