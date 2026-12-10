package net.glowcube.client.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class Crafting {
   public static final Crafting.Zutat HOLZ = stack -> pfad(stack).endsWith("_log");
   public static final Crafting.Zutat PLANKEN = stack -> pfad(stack).endsWith("_planks");
   public static final Crafting.Zutat STIEL = stack -> pfad(stack).equals("stick");
   public static final Crafting.Zutat STEIN = stack -> {
      String p = pfad(stack);
      return p.equals("cobblestone") || p.equals("cobbled_deepslate");
   };
   public static Crafting.Rezept PLANKEN_AUS_HOLZ = new Crafting.Rezept("Planken", 2, new Crafting.Zutat[]{HOLZ, null, null, null}, "_planks");
   public static Crafting.Rezept STIELE = new Crafting.Rezept("Stiele", 2, new Crafting.Zutat[]{PLANKEN, null, PLANKEN, null}, "stick");
   public static Crafting.Rezept WERKBANK = new Crafting.Rezept("Werkbank", 2, new Crafting.Zutat[]{PLANKEN, PLANKEN, PLANKEN, PLANKEN}, "crafting_table");
   public static Crafting.Rezept holzHacke = werkzeug3x3(PLANKEN, "wooden_pickaxe", true);
   public static Crafting.Rezept holzSchwert = schwert3x3(PLANKEN, "wooden_sword");
   public static Crafting.Rezept holzAxt = axt3x3(PLANKEN, "wooden_axe");
   public static Crafting.Rezept steinHacke = werkzeug3x3(STEIN, "stone_pickaxe", true);
   public static Crafting.Rezept steinSchwert = schwert3x3(STEIN, "stone_sword");
   public static Crafting.Rezept steinAxt = axt3x3(STEIN, "stone_axe");

   private Crafting() {
   }

   private static Minecraft mc() {
      return Minecraft.getInstance();
   }

   private static String pfad(ItemStack stack) {
      return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
   }

   private static Crafting.Rezept werkzeug3x3(Crafting.Zutat kopf, String ergebnis, boolean hacke) {
      return new Crafting.Rezept(ergebnis, 3, new Crafting.Zutat[]{kopf, kopf, kopf, null, STIEL, null, null, STIEL, null}, ergebnis);
   }

   private static Crafting.Rezept schwert3x3(Crafting.Zutat kopf, String ergebnis) {
      return new Crafting.Rezept(ergebnis, 3, new Crafting.Zutat[]{null, kopf, null, null, kopf, null, null, STIEL, null}, ergebnis);
   }

   private static Crafting.Rezept axt3x3(Crafting.Zutat kopf, String ergebnis) {
      return new Crafting.Rezept(ergebnis, 3, new Crafting.Zutat[]{kopf, kopf, null, kopf, STIEL, null, null, STIEL, null}, ergebnis);
   }

   public static Crafting.Ergebnis craften(Crafting.Rezept rezept) {
      if (mc().player == null) {
         return Crafting.Ergebnis.KEIN_ZIEL;
      } else {
         AbstractContainerMenu menu = mc().player.containerMenu;
         boolean istWerkbank = menu instanceof CraftingMenu;
         boolean istRucksack = menu instanceof InventoryMenu;
         if (rezept.breite() == 3 && !istWerkbank) {
            return Crafting.Ergebnis.BRAUCHT_WERKBANK;
         } else if (rezept.breite() == 2 && !istRucksack && !istWerkbank) {
            return Crafting.Ergebnis.BRAUCHT_WERKBANK;
         } else {
            int rasterAnfang = 1;
            int felderImMenu = rezept.breite() == 3 ? 9 : (istWerkbank ? 9 : 4);
            int menuBreite = felderImMenu == 9 ? 3 : 2;
            if (!genugZutaten(menu, rezept)) {
               return Crafting.Ergebnis.ZU_WENIG_ZUTATEN;
            } else {
               for (int i = 0; i < felderImMenu; i++) {
                  if (!menu.getSlot(rasterAnfang + i).getItem().isEmpty()) {
                     klick(menu, rasterAnfang + i, SlotKlick.Art.SCHNELL_UMLEGEN, 0);
                  }
               }

               for (int feld = 0; feld < rezept.felder().length; feld++) {
                  Crafting.Zutat zutat = rezept.felder()[feld];
                  if (zutat != null) {
                     int reihe = feld / rezept.breite();
                     int spalte = feld % rezept.breite();
                     int zielSlot = rasterAnfang + reihe * menuBreite + spalte;
                     int quelle = findeZutat(menu, zutat, felderImMenu);
                     if (quelle < 0) {
                        raeumeZeigerAuf(menu);
                        return Crafting.Ergebnis.ZU_WENIG_ZUTATEN;
                     }

                     klick(menu, quelle, SlotKlick.Art.AUFNEHMEN, 0);
                     klick(menu, zielSlot, SlotKlick.Art.AUFNEHMEN, 1);
                     klick(menu, quelle, SlotKlick.Art.AUFNEHMEN, 0);
                  }
               }

               klick(menu, 0, SlotKlick.Art.SCHNELL_UMLEGEN, 0);
               return Crafting.Ergebnis.FERTIG;
            }
         }
      }
   }

   private static boolean genugZutaten(AbstractContainerMenu menu, Crafting.Rezept rezept) {
      int rasterFelder = rezept.breite() == 3 ? 9 : 4;

      for (Crafting.Zutat zutat : eindeutig(rezept)) {
         int gebraucht = 0;

         for (Crafting.Zutat z : rezept.felder()) {
            if (z == zutat) {
               gebraucht++;
            }
         }

         int da = 0;

         for (int i = rasterFelder + 1; i < menu.slots.size(); i++) {
            ItemStack stack = menu.getSlot(i).getItem();
            if (zutat.test(stack)) {
               da += stack.getCount();
            }
         }

         if (da < gebraucht) {
            return false;
         }
      }

      return true;
   }

   private static List<Crafting.Zutat> eindeutig(Crafting.Rezept rezept) {
      List<Crafting.Zutat> liste = new ArrayList<>();

      for (Crafting.Zutat z : rezept.felder()) {
         if (z != null && !liste.contains(z)) {
            liste.add(z);
         }
      }

      return liste;
   }

   private static int findeZutat(AbstractContainerMenu menu, Crafting.Zutat zutat, int rasterFelder) {
      for (int i = rasterFelder + 1; i < menu.slots.size(); i++) {
         Slot slot = menu.getSlot(i);
         if (zutat.test(slot.getItem())) {
            return i;
         }
      }

      return -1;
   }

   private static void raeumeZeigerAuf(AbstractContainerMenu menu) {
      if (!menu.getCarried().isEmpty()) {
         for (int i = 10; i < menu.slots.size(); i++) {
            if (menu.getSlot(i).getItem().isEmpty()) {
               klick(menu, i, SlotKlick.Art.AUFNEHMEN, 0);
               return;
            }
         }
      }
   }

   private static void klick(AbstractContainerMenu menu, int slot, SlotKlick.Art art, int knopf) {
      SlotKlick.klick(menu.containerId, slot, knopf, art);
   }

   public static enum Ergebnis {
      FERTIG,
      BRAUCHT_WERKBANK,
      ZU_WENIG_ZUTATEN,
      KEIN_ZIEL;
   }

   public record Rezept(String name, int breite, Crafting.Zutat[] felder, String ergebnis) {
   }

   public interface Zutat extends Predicate<ItemStack> {
   }
}
