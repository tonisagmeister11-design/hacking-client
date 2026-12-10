package net.glowcube.client.module.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.glowcube.client.util.ColorUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class AufgesammeltHud extends HudModul {
   private final NumberSetting dauer = this.register(new NumberSetting("Dauer", "Wie viele Sekunden eine Zeile stehen bleibt", 6.0, 1.0, 20.0, 1.0));
   private Map<Item, Integer> vorher;
   private final List<AufgesammeltHud.Eintrag> eintraege = new ArrayList<>();

   public AufgesammeltHud() {
      super("Aufgesammelt", "Zeigt, was gerade ins Inventar kam oder es verliess", true);
   }

   @Override
   public void onEnable() {
      this.vorher = null;
      this.eintraege.clear();
   }

   @Override
   public void onDisable() {
      this.vorher = null;
      this.eintraege.clear();
   }

   @Override
   public void onTick() {
      if (mc.player != null) {
         Map<Item, Integer> jetzt = new HashMap<>();
         Map<Item, String> namen = new HashMap<>();
         Inventory inv = mc.player.getInventory();

         for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty()) {
               jetzt.merge(s.getItem(), s.getCount(), Integer::sum);
               namen.putIfAbsent(s.getItem(), s.getHoverName().getString());
            }
         }

         if (this.vorher != null && mc.player.containerMenu == mc.player.inventoryMenu) {
            for (Entry<Item, Integer> e : jetzt.entrySet()) {
               int alt = this.vorher.getOrDefault(e.getKey(), 0);
               if (e.getValue() != alt) {
                  this.melden(e.getKey(), namen.get(e.getKey()), e.getValue() - alt);
               }
            }

            for (Entry<Item, Integer> ex : this.vorher.entrySet()) {
               if (!jetzt.containsKey(ex.getKey())) {
                  this.melden(ex.getKey(), null, -ex.getValue());
               }
            }
         }

         this.vorher = jetzt;
      }
   }

   private void melden(Item item, String name, int menge) {
      for (AufgesammeltHud.Eintrag e : this.eintraege) {
         if (e.item == item && Integer.signum(e.menge) == Integer.signum(menge)) {
            e.menge += menge;
            e.zeit = System.currentTimeMillis();
            return;
         }
      }

      String anzeige = name != null ? name : new ItemStack(item).getHoverName().getString();
      this.eintraege.add(new AufgesammeltHud.Eintrag(item, anzeige, menge));
   }

   @Override
   public void vorbereiten() {
      long grenze = System.currentTimeMillis() - (long)(this.dauer.get() * 1000.0);
      Iterator<AufgesammeltHud.Eintrag> it = this.eintraege.iterator();

      while (it.hasNext()) {
         if (it.next().zeit < grenze) {
            it.remove();
         }
      }
   }

   private static String zeile(AufgesammeltHud.Eintrag e) {
      return (e.menge > 0 ? "+" : "") + e.menge + " " + e.name;
   }

   @Override
   public float breite(HudZeichner z) {
      float w = 0.0F;

      for (AufgesammeltHud.Eintrag e : this.eintraege) {
         w = Math.max(w, (float)z.breite(zeile(e)));
      }

      return w + 8.0F;
   }

   @Override
   public float hoehe() {
      return this.eintraege.size() * 11 + (this.eintraege.isEmpty() ? 0 : 2);
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      long jetzt = System.currentTimeMillis();
      float ganz = (float)(this.dauer.get() * 1000.0);

      for (int i = 0; i < this.eintraege.size(); i++) {
         AufgesammeltHud.Eintrag e = this.eintraege.get(i);
         float rest = Math.max(0.0F, Math.min(1.0F, (ganz - (float)(jetzt - e.zeit)) / 1000.0F));
         int farbe = e.menge > 0 ? -10493023 : -41107;
         z.text(zeile(e), x + 4.0F, y + 2.0F + i * 11, ColorUtil.fade(farbe, Math.max(0.15F, rest)), true);
      }
   }

   private static final class Eintrag {
      final Item item;
      final String name;
      int menge;
      long zeit;

      Eintrag(Item item, String name, int menge) {
         this.item = item;
         this.name = name;
         this.menge = menge;
         this.zeit = System.currentTimeMillis();
      }
   }
}
