package net.glowcube.client.hud;

import java.util.ArrayList;
import java.util.List;

public final class Meldungen {
   private static final List<Meldungen.Meldung> AKTIV = new ArrayList<>();
   public static Runnable ton;

   private Meldungen() {
   }

   public static synchronized void melden(String text, int farbe) {
      AKTIV.removeIf(m -> m.text().equals(text));
      AKTIV.add(new Meldungen.Meldung(text, farbe, System.currentTimeMillis()));

      while (AKTIV.size() > 6) {
         AKTIV.remove(0);
      }

      if (ton != null) {
         try {
            ton.run();
         } catch (Throwable var3) {
         }
      }
   }

   public static synchronized List<Meldungen.Meldung> aktuelle(long dauerMs) {
      long jetzt = System.currentTimeMillis();
      AKTIV.removeIf(m -> jetzt - m.seit() > dauerMs);
      return new ArrayList<>(AKTIV);
   }

   public record Meldung(String text, int farbe, long seit) {
   }
}
