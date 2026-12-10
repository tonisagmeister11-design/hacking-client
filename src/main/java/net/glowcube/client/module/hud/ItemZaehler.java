package net.glowcube.client.module.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.TextListSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.glowcube.client.util.Ids;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ItemZaehler extends HudModul {
   private final TextListSetting items = this.register(
      new TextListSetting(
         "Items",
         "Welche Items gezaehlt werden (z.B. diamond, ender_pearl)",
         "diamond",
         "netherite_ingot",
         "iron_ingot",
         "gold_ingot",
         "emerald",
         "ender_pearl",
         "golden_apple",
         "totem_of_undying",
         "end_crystal",
         "obsidian"
      )
   );
   private final BooleanSetting nullZeigen = this.register(new BooleanSetting("Auch 0 zeigen", "Items zeigen, von denen man gerade nichts hat", false));
   private final List<ItemStack> symbole = new ArrayList<>();
   private final List<Integer> anzahlen = new ArrayList<>();
   private final Map<String, ItemStack> symbolSpeicher = new HashMap<>();

   public ItemZaehler() {
      super("Item-Zaehler", "Zeigt, wie viel du von wichtigen Items hast", true, Category.HUD);
   }

   @Override
   public void vorbereiten() {
      this.symbole.clear();
      this.anzahlen.clear();
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         Map<String, Integer> zaehlung = new HashMap<>();
         Inventory inventar = mc.player.getInventory();

         for (int i = 0; i < inventar.getContainerSize(); i++) {
            ItemStack stack = inventar.getItem(i);
            if (!stack.isEmpty()) {
               zaehlung.merge(Ids.item(stack), stack.getCount(), Integer::sum);
            }
         }

         for (String name : this.items.werte()) {
            String kurz = name.trim().toLowerCase(Locale.ROOT);
            if (kurz.contains(":")) {
               kurz = kurz.substring(kurz.indexOf(58) + 1);
            }

            int anzahl = zaehlung.getOrDefault(kurz, 0);
            if (anzahl != 0 || this.nullZeigen.get()) {
               ItemStack symbol = this.symbolSpeicher.computeIfAbsent(kurz, k -> {
                  Item item = Ids.itemNachName(k);
                  return item == null ? ItemStack.EMPTY : new ItemStack(item);
               });
               if (!symbol.isEmpty()) {
                  this.symbole.add(symbol);
                  this.anzahlen.add(anzahl);
               }
            }
         }
      }
   }

   @Override
   public float breite(HudZeichner z) {
      float w = 20.0F;

      for (int anzahl : this.anzahlen) {
         w = Math.max(w, (float)(22 + z.breite(String.valueOf(anzahl))));
      }

      return w + 4.0F;
   }

   @Override
   public float hoehe() {
      return this.symbole.isEmpty() ? 0.0F : this.symbole.size() * 17 + 3;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      z.rundRect(x, y, this.breite(z), this.hoehe(), 3.0F, -1726999520);

      for (int i = 0; i < this.symbole.size(); i++) {
         float zy = y + 2.0F + i * 17;
         z.gegenstand(this.symbole.get(i), (int)x + 2, (int)zy);
         int anzahl = this.anzahlen.get(i);
         z.text(String.valueOf(anzahl), x + 21.0F, zy + 5.0F, anzahl == 0 ? -41107 : -854529, true);
      }
   }
}
