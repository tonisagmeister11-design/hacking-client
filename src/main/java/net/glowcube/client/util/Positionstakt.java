package net.glowcube.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

public final class Positionstakt {
   private static boolean schonPosition;
   private static boolean drin;

   private Positionstakt() {
   }

   public static void vorSenden(Packet<?> packet) {
      if (packet instanceof ServerboundClientTickEndPacket) {
         schonPosition = false;
      } else if (packet instanceof ServerboundMovePlayerPacket bewegung && bewegung.hasPosition()) {
         if (schonPosition && !drin) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() != null) {
               drin = true;

               try {
                  mc.getConnection().send(ServerboundClientTickEndPacket.INSTANCE);
               } finally {
                  drin = false;
               }
            }
         }

         schonPosition = true;
      }
   }
}
