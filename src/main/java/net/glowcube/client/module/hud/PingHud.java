package net.glowcube.client.module.hud;

import net.glowcube.client.hud.TextHudModul;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class PingHud extends TextHudModul {
   public PingHud() {
      super("Ping", "Zeigt die Latenz zum Server");
   }

   @Override
   protected String text() {
      if (mc.player != null && mc.player.connection != null) {
         PlayerInfo info = mc.player.connection.getPlayerInfo(mc.player.getUUID());
         return (info == null ? 0 : info.getLatency()) + " ms";
      } else {
         return "0 ms";
      }
   }
}
