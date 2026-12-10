package net.glowcube.client.module.agent;

import net.glowcube.client.agent.Auftrag;
import net.glowcube.client.core.setting.ModeSetting;

public final class GuardianAgent extends AgentModul {
   public GuardianAgent() {
      super(Auftrag.WAECHTER, "Leibwaechter, die alles Feindliche um dich herum bekaempfen");
   }

   @Override
   protected ModeSetting artEinstellung(String vor) {
      return new ModeSetting(vor + "Ausruestung", "Ruestung und Schwert dieses Waechters", "Diamant", "Eisen", "Diamant", "Netherite");
   }
}
