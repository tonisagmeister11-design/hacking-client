package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.mixininterface.AmBodenSetzbar;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

public final class NoFall extends Module {
   private static NoFall instance;

   public NoFall() {
      super("NoFall", "Kein Sturzschaden", Category.MOVEMENT, 17);
      instance = this;
   }

   @Override
   public boolean onPacketSend(Packet<?> packet) {
      if (packet instanceof ServerboundMovePlayerPacket) {
         ((AmBodenSetzbar)packet).glowcube$setzeAmBoden(true);
      }

      return false;
   }

   @Override
   public void onTick() {
      this.player().resetFallDistance();
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }
}
