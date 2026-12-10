package net.glowcube.client.core;

import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.util.Rotations;
import net.minecraft.network.protocol.Packet;

public final class Packets {
   private static boolean drin;

   private Packets() {
   }

   public static boolean send(Packet<?> packet) {
      return verteilen(packet, true);
   }

   public static boolean receive(Packet<?> packet) {
      return verteilen(packet, false);
   }

   public static boolean sendMovement() {
      ModuleManager modules = GlowCubeClient.modules();
      if (!drin && modules != null) {
         drin = true;

         boolean var2;
         try {
            Rotations.vorPaket();
            boolean unterbunden = modules.onSendMovement();
            if (unterbunden) {
               Rotations.nachPaket();
            }

            return unterbunden;
         } catch (Throwable var6) {
            GlowCubeClient.LOGGER.error("Fehler vor dem Bewegungspaket", var6);
            Rotations.nachPaket();
            var2 = false;
         } finally {
            drin = false;
         }

         return var2;
      } else {
         return false;
      }
   }

   public static void afterMovement() {
      try {
         Rotations.nachPaket();
      } catch (Throwable var1) {
         GlowCubeClient.LOGGER.error("Fehler nach dem Bewegungspaket", var1);
      }
   }

   public static boolean blockClientMove() {
      ModuleManager modules = GlowCubeClient.modules();
      if (modules == null) {
         return false;
      } else {
         try {
            return modules.blockClientMove();
         } catch (Throwable var2) {
            return false;
         }
      }
   }

   private static boolean verteilen(Packet<?> packet, boolean hinaus) {
      if (!drin && packet != null) {
         ModuleManager modules = GlowCubeClient.modules();
         if (modules == null) {
            return false;
         } else {
            drin = true;

            boolean var4;
            try {
               return hinaus ? modules.onPacketSend(packet) : modules.onPacketReceive(packet);
            } catch (Throwable var8) {
               GlowCubeClient.LOGGER.error("Fehler beim Paket-Haken", var8);
               var4 = false;
            } finally {
               drin = false;
            }

            return var4;
         }
      } else {
         return false;
      }
   }
}
