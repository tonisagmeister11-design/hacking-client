package net.glowcube.client.hud;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;

public final class KlickZaehler {
   private static final KlickZaehler.Liste LINKS = new KlickZaehler.Liste();
   private static final KlickZaehler.Liste RECHTS = new KlickZaehler.Liste();
   private static boolean linksVorher;
   private static boolean rechtsVorher;

   private KlickZaehler() {
   }

   public static void aktualisieren() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.options != null) {
         boolean links = mc.options.keyAttack.isDown();
         boolean rechts = mc.options.keyUse.isDown();
         if (links && !linksVorher) {
            LINKS.klick();
         }

         if (rechts && !rechtsVorher) {
            RECHTS.klick();
         }

         linksVorher = links;
         rechtsVorher = rechts;
         LINKS.aufraeumen();
         RECHTS.aufraeumen();
      }
   }

   public static int links() {
      return LINKS.anzahl();
   }

   public static int rechts() {
      return RECHTS.anzahl();
   }

   private static final class Liste {
      private final ArrayDeque<Long> klicks = new ArrayDeque<>();

      void klick() {
         this.klicks.addLast(System.currentTimeMillis());
      }

      void aufraeumen() {
         long jetzt = System.currentTimeMillis();

         while (!this.klicks.isEmpty() && jetzt - this.klicks.peekFirst() > 1000L) {
            this.klicks.removeFirst();
         }
      }

      int anzahl() {
         return this.klicks.size();
      }
   }
}
