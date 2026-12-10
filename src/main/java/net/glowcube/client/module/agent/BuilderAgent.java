package net.glowcube.client.module.agent;

import java.util.List;
import net.glowcube.client.agent.Auftrag;
import net.glowcube.client.bauplan.Bauplaene;
import net.glowcube.client.core.setting.ModeSetting;

public final class BuilderAgent extends AgentModul {
   public BuilderAgent() {
      super(Auftrag.BAUMEISTER, "Baut Schematics vor dir auf deiner Hoehe - mehrere nebeneinander");
   }

   @Override
   protected ModeSetting artEinstellung(String vor) {
      List<String> namen = Bauplaene.namen();
      return new ModeSetting(vor + "Schematic", "Was dieser Builder baut", namen.get(0), namen.toArray(new String[0]));
   }
}
