package net.glowcube.client.matrix;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Rohe Bytes auf dem Kanal adminfield:matrix (kompatibel zu Bukkit-Plugin-Messages, ohne Laengenpraefix). */
public record MatrixPaket(byte[] daten) implements CustomPacketPayload {
   public static final CustomPacketPayload.Type<MatrixPaket> TYP = new CustomPacketPayload.Type<>(Identifier.parse(MatrixProtokoll.KANAL));
   public static final StreamCodec<FriendlyByteBuf, MatrixPaket> CODEC = StreamCodec.of(
      (buf, paket) -> buf.writeBytes(paket.daten),
      buf -> {
         byte[] b = new byte[buf.readableBytes()];
         buf.readBytes(b);
         return new MatrixPaket(b);
      }
   );

   @Override
   public CustomPacketPayload.Type<MatrixPaket> type() {
      return TYP;
   }
}
