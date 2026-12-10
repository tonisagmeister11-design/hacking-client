package net.glowcube.client.module.agent;

import net.glowcube.client.agent.Auftrag;

public final class SteinAgent extends AgentModul {
   public SteinAgent() {
      super(Auftrag.STEIN, "Schickt einen Agenten los, der Stein abbaut");
   }
}
