package net.glowcube.client.module.player;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.Ids;
import net.glowcube.client.util.InvUtils;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class AutoArmor extends Module {
   private static final EquipmentSlot[] PLAETZE = new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
   private static final String[] ENDUNGEN = new String[]{"_boots", "_leggings", "_chestplate", "_helmet"};
   private final NumberSetting pause = this.register(new NumberSetting("Pause", "Ticks zwischen zwei Wechseln", 3.0, 0.0, 20.0, 1.0));
   private final BooleanSetting elytra = this.register(
      new BooleanSetting("Elytra behalten", "Eine angelegte Elytra nicht durch einen Brustpanzer ersetzen", true)
   );
   private int warten;

   public AutoArmor() {
      super("AutoArmor", "Zieht von selbst die beste Ruestung an", Category.PLAYER);
   }

   @Override
   public void onTick() {
      if (this.warten > 0) {
         this.warten--;
      } else if (this.player().containerMenu == this.player().inventoryMenu) {
         for (int i = 0; i < PLAETZE.length; i++) {
            ItemStack jetzt = this.player().getItemBySlot(PLAETZE[i]);
            if (!this.elytra.get() || PLAETZE[i] != EquipmentSlot.CHEST || !Ids.item(jetzt).equals("elytra")) {
               int bester = wert(jetzt, i);
               int platz = -1;

               for (int j = 0; j <= 35; j++) {
                  int w = wert(this.player().getInventory().getItem(j), i);
                  if (w > bester) {
                     bester = w;
                     platz = j;
                  }
               }

               if (platz >= 0) {
                  InvUtils.verschieben().von(platz).nachRuestung(36 + i);
                  this.warten = this.pause.getInt();
                  return;
               }
            }
         }
      }
   }

   static int wert(ItemStack stack, int platz) {
      String id = Ids.item(stack);
      if (id.isEmpty()) {
         return -1;
      } else {
         boolean passt = id.endsWith(ENDUNGEN[platz]) || platz == 3 && id.equals("turtle_helmet");
         if (!passt) {
            return -1;
         } else {
            int material;
            if (id.startsWith("netherite")) {
               material = 7;
            } else if (id.startsWith("diamond")) {
               material = 6;
            } else if (id.startsWith("iron")) {
               material = 5;
            } else if (id.startsWith("turtle")) {
               material = 4;
            } else if (id.startsWith("chainmail") || id.startsWith("copper")) {
               material = 3;
            } else if (id.startsWith("golden")) {
               material = 2;
            } else {
               material = 1;
            }

            int wert = material * 100 + (stack.isEnchanted() ? 20 : 0);
            if (stack.isDamageableItem() && stack.getMaxDamage() > 0) {
               wert += 10 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
            }

            return wert;
         }
      }
   }
}
