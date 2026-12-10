package net.glowcube.client.util;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public final class Ids {
   private static Map<String, Item> itemsNachName;

   private Ids() {
   }

   public static String item(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath() : "";
   }

   public static String item(Item item) {
      return BuiltInRegistries.ITEM.getKey(item).getPath();
   }

   public static String block(BlockState zustand) {
      return BuiltInRegistries.BLOCK.getKey(zustand.getBlock()).getPath();
   }

   public static String wesen(Entity wesen) {
      return BuiltInRegistries.ENTITY_TYPE.getKey(wesen.getType()).getPath();
   }

   public static Item itemNachName(String name) {
      if (itemsNachName == null) {
         Map<String, Item> karte = new HashMap<>();

         for (Item item : BuiltInRegistries.ITEM) {
            karte.put(item(item), item);
         }

         itemsNachName = karte;
      }

      String kurz = name.trim().toLowerCase(Locale.ROOT);
      int doppelpunkt = kurz.indexOf(58);
      if (doppelpunkt >= 0) {
         kurz = kurz.substring(doppelpunkt + 1);
      }

      return itemsNachName.get(kurz);
   }
}
