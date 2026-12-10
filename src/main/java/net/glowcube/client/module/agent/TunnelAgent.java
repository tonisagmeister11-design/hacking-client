package net.glowcube.client.module.agent;

import net.glowcube.client.agent.Auftrag;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;

public final class TunnelAgent extends AgentModul {
   public TunnelAgent() {
      super(Auftrag.TUNNEL, "Graebt einen Tunnel in deine Blickrichtung, mit Fackeln, und sammelt die Erze");
   }

   @Override
   protected ModeSetting artEinstellung(String vor) {
      return new ModeSetting(vor + "Groesse", "Breite x Hoehe des Tunnels", "3x3", "1x2", "2x2", "3x3");
   }

   @Override
   protected NumberSetting zahlEinstellung(String vor) {
      return new NumberSetting(vor + "Laenge", "Wie viele Bloecke weit dieser Agent graebt", 64.0, 8.0, 512.0, 8.0);
   }
}
