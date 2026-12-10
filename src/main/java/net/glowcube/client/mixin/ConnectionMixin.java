package net.glowcube.client.mixin;

import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.glowcube.client.core.Packets;
import net.glowcube.client.util.Positionstakt;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Connection.class})
public abstract class ConnectionMixin {
   @Inject(
      method = {"send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void glowcube$senden(Packet<?> packet, ChannelFutureListener listener, CallbackInfo info) {
      if (Packets.send(packet)) {
         info.cancel();
      } else {
         Positionstakt.vorSenden(packet);
      }
   }

   @Inject(
      method = {"channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/Connection;genericsFtw(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;)V",
         shift = Shift.BEFORE
      )},
      cancellable = true
   )
   private void glowcube$empfangen(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo info) {
      if (Packets.receive(packet)) {
         info.cancel();
      }
   }
}
