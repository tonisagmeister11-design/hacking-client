package net.glowcube.client.module.hud;

import net.glowcube.client.hud.TextHudModul;

public final class SpielerzahlHud extends TextHudModul {
   public SpielerzahlHud() {
      super("Spielerzahl", "Zeigt, wie viele Spieler online sind");
   }

   @Override
   protected String text() {
      if (mc.player != null && mc.player.connection != null) {
         int anzahl = mc.player.connection.getOnlinePlayers().size();
         return anzahl == 1 ? "1 Spieler" : anzahl + " Spieler";
      } else {
         return "0 Spieler";
      }
   }
}
