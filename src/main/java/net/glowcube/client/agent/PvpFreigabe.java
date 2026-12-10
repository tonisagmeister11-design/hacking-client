package net.glowcube.client.agent;

import net.minecraft.client.Minecraft;

public final class PvpFreigabe {
   private static volatile boolean vomServer;

   private PvpFreigabe() {
   }

   public static boolean erlaubt() {
      return Minecraft.getInstance().getSingleplayerServer() != null || vomServer;
   }

   public static void vomServerErlaubt() {
      vomServer = true;
   }

   public static void zuruecksetzen() {
      vomServer = false;
   }
}
