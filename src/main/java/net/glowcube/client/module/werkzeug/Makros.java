package net.glowcube.client.module.werkzeug;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.TextListSetting;
import net.glowcube.client.hud.Meldungen;
import net.glowcube.client.render.Netz;

public final class Makros extends Module {
   private final TextListSetting liste = this.register(new TextListSetting("Makros", "Je Zeile \"TASTE: /befehl\", \"TASTE: text\" oder \"TASTE: modul Name\""));
   private final Set<Integer> unten = new HashSet<>();

   public Makros() {
      super("Makros", "Eigene Tasten fuer Befehle, Nachrichten und Module", Category.WERKZEUG);
   }

   @Override
   public void onTick() {
      if (Netz.bildschirm() != null) {
         this.unten.clear();
      } else {
         for (String zeile : this.liste.werte()) {
            int doppelpunkt = zeile.indexOf(58);
            if (doppelpunkt > 0) {
               int taste = taste(zeile.substring(0, doppelpunkt));
               if (taste >= 0) {
                  boolean jetzt = Netz.tasteUnten(taste);
                  if (jetzt && !this.unten.contains(taste)) {
                     this.ausfuehren(zeile.substring(doppelpunkt + 1).trim());
                  }

                  if (jetzt) {
                     this.unten.add(taste);
                  } else {
                     this.unten.remove(taste);
                  }
               }
            }
         }
      }
   }

   private void ausfuehren(String was) {
      if (!was.isEmpty()) {
         if (was.startsWith("/")) {
            this.player().connection.sendCommand(was.substring(1));
         } else if (was.toLowerCase(Locale.ROOT).startsWith("modul ")) {
            Module modul = GlowCubeClient.modules().get(was.substring(6).trim());
            if (modul == null) {
               Meldungen.melden("Makro: kein Modul \"" + was.substring(6).trim() + "\"", -41107);
               return;
            }

            modul.toggle();
            Meldungen.melden(modul.name() + (modul.isEnabled() ? " an" : " aus"), -9707382);
         } else {
            this.player().connection.sendChat(was);
         }
      }
   }

   static int taste(String name) {
      String n = name.trim().toUpperCase(Locale.ROOT);
      if (n.length() == 1) {
         char c = n.charAt(0);
         return (c < 65 || c > 90) && (c < 48 || c > 57) ? -1 : c;
      } else {
         try {
            if (n.startsWith("NUM")) {
               int ziffer = Integer.parseInt(n.substring(3));
               return ziffer >= 0 && ziffer <= 9 ? 320 + ziffer : -1;
            } else if (!n.startsWith("F")) {
               return -1;
            } else {
               int nummer = Integer.parseInt(n.substring(1));
               return nummer >= 1 && nummer <= 12 ? 289 + nummer : -1;
            }
         } catch (NumberFormatException var3) {
            return -1;
         }
      }
   }
}
