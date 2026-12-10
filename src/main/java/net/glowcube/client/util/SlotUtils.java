package net.glowcube.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.inventory.StonecutterMenu;

public final class SlotUtils {
   public static final int HOTBAR_START = 0;
   public static final int HOTBAR_END = 8;
   public static final int MAIN_START = 9;
   public static final int MAIN_END = 35;
   public static final int ARMOR_START = 36;
   public static final int ARMOR_END = 39;
   public static final int OFFHAND = 40;

   private SlotUtils() {
   }

   public static int indexToId(int i) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return -1;
      } else {
         AbstractContainerMenu menu = mc.player.containerMenu;
         if (menu instanceof InventoryMenu) {
            return rucksack(i);
         } else if (menu instanceof ChestMenu truhe) {
            return behaelter(i, truhe.getRowCount());
         } else if (menu instanceof ShulkerBoxMenu) {
            return behaelter(i, 3);
         } else if (menu instanceof CraftingMenu) {
            return versetzt(i, 37, 1);
         } else if (menu instanceof FurnaceMenu || menu instanceof BlastFurnaceMenu || menu instanceof SmokerMenu) {
            return versetzt(i, 30, 3);
         } else if (menu instanceof DispenserMenu || menu instanceof CrafterMenu) {
            return i <= 8 ? 36 + i : (istHaupt(i) ? i : -1);
         } else if (menu instanceof EnchantmentMenu || menu instanceof StonecutterMenu) {
            return versetzt(i, 29, 2);
         } else if (menu instanceof BrewingStandMenu || menu instanceof HopperMenu) {
            return versetzt(i, 32, 5);
         } else if (menu instanceof MerchantMenu || menu instanceof CartographyTableMenu || menu instanceof GrindstoneMenu) {
            return versetzt(i, 30, 3);
         } else if (menu instanceof BeaconMenu) {
            return versetzt(i, 28, 1);
         } else {
            return !(menu instanceof LoomMenu) && !(menu instanceof SmithingMenu) ? -1 : versetzt(i, 31, 4);
         }
      }
   }

   private static int rucksack(int i) {
      if (istHotbar(i)) {
         return 36 + i;
      } else if (istRuestung(i)) {
         return 8 - (i - 36);
      } else {
         return i == 40 ? 45 : i;
      }
   }

   private static int behaelter(int i, int reihen) {
      if (istHotbar(i)) {
         return (reihen + 3) * 9 + i;
      } else {
         return istHaupt(i) ? reihen * 9 + (i - 9) : -1;
      }
   }

   private static int versetzt(int i, int hotbar, int haupt) {
      if (istHotbar(i)) {
         return hotbar + i;
      } else {
         return istHaupt(i) ? haupt + (i - 9) : -1;
      }
   }

   public static boolean istHotbar(int i) {
      return i >= 0 && i <= 8;
   }

   public static boolean istHaupt(int i) {
      return i >= 9 && i <= 35;
   }

   public static boolean istRuestung(int i) {
      return i >= 36 && i <= 39;
   }
}
