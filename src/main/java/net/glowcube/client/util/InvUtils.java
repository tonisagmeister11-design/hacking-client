package net.glowcube.client.util;

import java.util.function.Predicate;
import net.glowcube.client.mixin.MultiPlayerGameModeAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public final class InvUtils {
   private static final InvUtils.Aktion AKTION = new InvUtils.Aktion();
   public static int vorherigerPlatz = -1;

   private InvUtils() {
   }

   private static Minecraft mc() {
      return Minecraft.getInstance();
   }

   private static Predicate<ItemStack> einesVon(Item... items) {
      return stack -> {
         for (Item item : items) {
            if (stack.is(item)) {
               return true;
            }
         }

         return false;
      };
   }

   public static boolean inHaupthand(Predicate<ItemStack> pruefung) {
      return mc().player != null && pruefung.test(mc().player.getMainHandItem());
   }

   public static boolean inNebenhand(Predicate<ItemStack> pruefung) {
      return mc().player != null && pruefung.test(mc().player.getOffhandItem());
   }

   public static FindItemResult findeInHotbar(Item... items) {
      return findeInHotbar(einesVon(items));
   }

   public static FindItemResult findeInHotbar(Predicate<ItemStack> passt) {
      if (mc().player == null) {
         return new FindItemResult(-1, 0);
      } else if (inNebenhand(passt)) {
         return new FindItemResult(40, mc().player.getOffhandItem().getCount());
      } else {
         return inHaupthand(passt)
            ? new FindItemResult(mc().player.getInventory().getSelectedSlot(), mc().player.getMainHandItem().getCount())
            : finde(passt, 0, 8);
      }
   }

   public static FindItemResult finde(Item... items) {
      return finde(einesVon(items));
   }

   public static FindItemResult finde(Predicate<ItemStack> passt) {
      return mc().player == null ? new FindItemResult(-1, 0) : finde(passt, 0, mc().player.getInventory().getContainerSize() - 1);
   }

   public static FindItemResult finde(Predicate<ItemStack> passt, int von, int bis) {
      if (mc().player == null) {
         return new FindItemResult(-1, 0);
      } else {
         int platz = -1;
         int anzahl = 0;

         for (int i = von; i <= bis; i++) {
            ItemStack stack = mc().player.getInventory().getItem(i);
            if (passt.test(stack)) {
               if (platz == -1) {
                  platz = i;
               }

               anzahl += stack.getCount();
            }
         }

         return new FindItemResult(platz, anzahl);
      }
   }

   public static FindItemResult schnellstesWerkzeug(BlockState zustand) {
      if (mc().player == null) {
         return new FindItemResult(-1, 0);
      } else {
         float bestes = 1.0F;
         int platz = -1;

         for (int i = 0; i < 9; i++) {
            ItemStack stack = mc().player.getInventory().getItem(i);
            if (stack.isCorrectToolForDrops(zustand)) {
               float wert = stack.getDestroySpeed(zustand);
               if (wert > bestes) {
                  bestes = wert;
                  platz = i;
               }
            }
         }

         return new FindItemResult(platz, 1);
      }
   }

   public static boolean tausche(int platz, boolean zurueck) {
      if (platz == 40) {
         return true;
      } else if (platz >= 0 && platz <= 8 && mc().player != null) {
         if (zurueck && vorherigerPlatz == -1) {
            vorherigerPlatz = mc().player.getInventory().getSelectedSlot();
         } else if (!zurueck) {
            vorherigerPlatz = -1;
         }

         mc().player.getInventory().setSelectedSlot(platz);
         ((MultiPlayerGameModeAccessor)mc().gameMode).glowcube$auswahlMelden();
         return true;
      } else {
         return false;
      }
   }

   public static boolean tauscheZurueck() {
      if (vorherigerPlatz == -1) {
         return false;
      } else {
         boolean ergebnis = tausche(vorherigerPlatz, false);
         vorherigerPlatz = -1;
         return ergebnis;
      }
   }

   public static InvUtils.Aktion verschieben() {
      AKTION.art = SlotKlick.Art.AUFNEHMEN;
      AKTION.zweiKlicks = true;
      return AKTION;
   }

   public static InvUtils.Aktion klicken() {
      AKTION.art = SlotKlick.Art.AUFNEHMEN;
      return AKTION;
   }

   public static void handLeeren() {
      if (mc().player != null && !mc().player.containerMenu.getCarried().isEmpty()) {
         SlotKlick.klick(mc().player.containerMenu.containerId, -999, 0, SlotKlick.Art.AUFNEHMEN);
      }
   }

   public static final class Aktion {
      private SlotKlick.Art art;
      private boolean zweiKlicks;
      private int von = -1;
      private int nach = -1;
      private int daten;
      private boolean inSichSelbst;

      private Aktion() {
      }

      public InvUtils.Aktion von(int index) {
         this.von = SlotUtils.indexToId(index);
         return this;
      }

      public void nachNebenhand() {
         this.nach = SlotUtils.indexToId(40);
         this.ausfuehren();
      }

      public void nachRuestung(int index) {
         this.nach = SlotUtils.indexToId(index);
         this.ausfuehren();
      }

      public void nachHotbar(int i) {
         this.nach = SlotUtils.indexToId(0 + i);
         this.ausfuehren();
      }

      private void ausfuehren() {
         if (InvUtils.mc().player == null) {
            this.zuruecksetzen();
         } else {
            boolean zeigerWarLeer = InvUtils.mc().player.containerMenu.getCarried().isEmpty();
            SlotKlick.Art vorherigeArt = this.art;
            boolean vorherigeZweiKlicks = this.zweiKlicks;
            int vorherVon = this.von;
            int vorherNach = this.nach;
            if (this.art != null && this.von != -1 && this.nach != -1) {
               this.klick(this.von);
               if (this.zweiKlicks) {
                  this.klick(this.nach);
               }
            }

            this.zuruecksetzen();
            if (!this.inSichSelbst
               && zeigerWarLeer
               && vorherigeArt == SlotKlick.Art.AUFNEHMEN
               && vorherigeZweiKlicks
               && vorherVon != -1
               && vorherNach != -1
               && !InvUtils.mc().player.containerMenu.getCarried().isEmpty()) {
               this.inSichSelbst = true;
               InvUtils.klicken().vonId(vorherVon).nachId(vorherVon);
               this.inSichSelbst = false;
            }
         }
      }

      private InvUtils.Aktion vonId(int id) {
         this.von = id;
         return this;
      }

      private void nachId(int id) {
         this.nach = id;
         this.ausfuehren();
      }

      private void zuruecksetzen() {
         this.art = null;
         this.zweiKlicks = false;
         this.von = -1;
         this.nach = -1;
         this.daten = 0;
      }

      private void klick(int id) {
         SlotKlick.klick(InvUtils.mc().player.containerMenu.containerId, id, this.daten, this.art);
      }
   }
}
