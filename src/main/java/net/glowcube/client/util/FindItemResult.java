package net.glowcube.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

public record FindItemResult(int slot, int count) {
   public boolean found() {
      return this.slot != -1;
   }

   public InteractionHand hand() {
      Minecraft mc = Minecraft.getInstance();
      if (this.slot == 40) {
         return InteractionHand.OFF_HAND;
      } else {
         return mc.player != null && this.slot == mc.player.getInventory().getSelectedSlot() ? InteractionHand.MAIN_HAND : null;
      }
   }

   public boolean isOffhand() {
      return this.hand() == InteractionHand.OFF_HAND;
   }

   public boolean isHotbar() {
      return this.slot >= 0 && this.slot <= 8;
   }
}
