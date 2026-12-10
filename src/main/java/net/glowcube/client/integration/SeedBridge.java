package net.glowcube.client.integration;

import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.module.world.OreSim;

public final class SeedBridge {
   private static volatile Long gefundenerSeed;

   public static Long seed() {
      return gefundenerSeed;
   }

   public static void setzeSeed(Long seed) {
      gefundenerSeed = seed;

      try {
         if (GlowCubeClient.modules() != null) {
            GlowCubeClient.modules().get(OreSim.class).seedGewechselt();
         }
      } catch (RuntimeException var2) {
         GlowCubeClient.LOGGER.warn("OreSim liess sich nicht benachrichtigen", var2);
      }
   }

   public static Double bits() {
      return null;
   }
}
