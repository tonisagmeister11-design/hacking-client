package net.glowcube.client.mixin;

import net.glowcube.client.module.world.AntiChunkBan;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.FriendlyByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({FriendlyByteBuf.class})
public abstract class FriendlyByteBufMixin {
   @ModifyArg(
      method = {"readNbt(Lio/netty/buffer/ByteBuf;)Lnet/minecraft/nbt/CompoundTag;"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/FriendlyByteBuf;readNbt(Lio/netty/buffer/ByteBuf;Lnet/minecraft/nbt/NbtAccounter;)Lnet/minecraft/nbt/Tag;"
      )},
      require = 0
   )
   private static NbtAccounter glowcube$ohneGrenze(NbtAccounter waechter) {
      return AntiChunkBan.aktiv() ? NbtAccounter.unlimitedHeap() : waechter;
   }
}
