package net.glowcube.client.mixin;

import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ServerboundInteractPacket.class})
public interface ServerboundInteractPacketAccessor {
   @Accessor("entityId")
   int glowcube$zielNummer();
}
