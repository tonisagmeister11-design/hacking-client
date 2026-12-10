package net.glowcube.client.module.player;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;

public final class XCarry extends Module {
   public XCarry() {
      super("XCarry", "Vier Extra-Plaetze im Bastelgitter", Category.PLAYER);
   }

   @Override
   public boolean onPacketSend(Packet<?> packet) {
      return packet instanceof ServerboundContainerClosePacket p && p.getContainerId() == 0;
   }
}
