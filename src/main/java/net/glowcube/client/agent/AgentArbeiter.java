package net.glowcube.client.agent;

import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;

interface AgentArbeiter {
   UUID besitzer();

   Auftrag auftrag();

   int nummer();

   String titel();

   boolean beimZurueckkehren();

   boolean fertig();

   void zurueckrufen();

   void einstellen(AgentWerte var1);

   void tick(MinecraftServer var1);

   void notfallUebergabe(MinecraftServer var1);

   void aufraeumen();

   Entity koerper();

   String zustandText();

   int beute();

   default long reservierung() {
      return Long.MIN_VALUE;
   }
}
