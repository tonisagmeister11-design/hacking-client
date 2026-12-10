package net.glowcube.client.agent;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record AgentPaket(String text) implements CustomPacketPayload {
   public static final Type<AgentPaket> TYP = new Type(Identifier.fromNamespaceAndPath("glowcube", "agent"));
   public static final StreamCodec<ByteBuf, AgentPaket> CODEC = ByteBufCodecs.STRING_UTF8.map(AgentPaket::new, AgentPaket::text);

   public Type<? extends CustomPacketPayload> type() {
      return TYP;
   }
}
