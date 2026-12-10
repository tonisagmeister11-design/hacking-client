package net.glowcube.client.module.agent;

import net.glowcube.client.agent.Auftrag;
import net.glowcube.client.core.setting.NumberSetting;

public final class FarmAgent extends AgentModul {
   public FarmAgent() {
      super(Auftrag.BAUER, "Erntet reife Felder, pflanzt neu und bringt dir die Ernte");
   }

   @Override
   protected NumberSetting zahlEinstellung(String vor) {
      return new NumberSetting(vor + "Radius", "Wie weit um den Startpunkt dieser Agent erntet", 16.0, 4.0, 48.0, 1.0);
   }
}
