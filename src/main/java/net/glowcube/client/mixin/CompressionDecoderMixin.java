package net.glowcube.client.mixin;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import java.util.List;
import net.glowcube.client.module.world.AntiChunkBan;
import net.minecraft.network.CompressionDecoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({CompressionDecoder.class})
public abstract class CompressionDecoderMixin {
   @Shadow
   private boolean validateDecompressed;
   @Unique
   private boolean glowcube$umgelegt;

   @Inject(
      method = {"decode"},
      at = {@At("HEAD")}
   )
   private void glowcube$grenzeHeben(ChannelHandlerContext ctx, ByteBuf eingang, List<Object> ausgang, CallbackInfo info) {
      if (AntiChunkBan.aktiv()) {
         if (!this.glowcube$umgelegt) {
            this.glowcube$umgelegt = true;
            this.validateDecompressed = false;
         }
      } else if (this.glowcube$umgelegt) {
         this.glowcube$umgelegt = false;
         this.validateDecompressed = true;
      }
   }
}
