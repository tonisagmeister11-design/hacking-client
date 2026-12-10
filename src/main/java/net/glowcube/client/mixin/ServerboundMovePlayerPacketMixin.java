package net.glowcube.client.mixin;

import net.glowcube.client.mixininterface.AmBodenSetzbar;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@Mixin({ServerboundMovePlayerPacket.class})
public abstract class ServerboundMovePlayerPacketMixin implements AmBodenSetzbar {
   @Shadow
   @Final
   @Mutable
   private boolean onGround;

   @Override
   public void glowcube$setzeAmBoden(boolean wert) {
      this.onGround = wert;
   }
}
