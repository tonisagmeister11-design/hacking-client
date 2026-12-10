package net.glowcube.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ContainerInput;

public final class SlotKlick {
   private SlotKlick() {
   }

   public static void klick(int containerId, int slot, int knopf, SlotKlick.Art art) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.gameMode != null) {
         ContainerInput eingabe = art == SlotKlick.Art.SCHNELL_UMLEGEN ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP;
         mc.gameMode.handleContainerInput(containerId, slot, knopf, eingabe, mc.player);
      }
   }

   public static enum Art {
      AUFNEHMEN,
      SCHNELL_UMLEGEN;
   }
}
