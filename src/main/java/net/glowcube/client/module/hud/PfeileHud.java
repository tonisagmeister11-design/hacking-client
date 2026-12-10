package net.glowcube.client.module.hud;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PfeileHud extends HudModul {
   private final BooleanSetting nurMitBogen = this.register(new BooleanSetting("Nur mit Bogen", "Nur zeigen, wenn Bogen oder Armbrust in der Hand ist", false));
   private static ItemStack symbol;
   private int anzahl;
   private boolean sichtbar;

   public PfeileHud() {
      super("Pfeile", "Zeigt, wie viele Pfeile du dabeihast", true, Category.PVP_HUD);
   }

   @Override
   public void vorbereiten() {
      this.anzahl = 0;
      this.sichtbar = mc.player != null;
      if (this.sichtbar) {
         if (this.nurMitBogen.get()) {
            ItemStack hand = mc.player.getMainHandItem();
            this.sichtbar = hand.is(Items.BOW) || hand.is(Items.CROSSBOW);
         }

         Inventory inv = mc.player.getInventory();

         for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(Items.ARROW) || s.is(Items.SPECTRAL_ARROW) || s.is(Items.TIPPED_ARROW)) {
               this.anzahl = this.anzahl + s.getCount();
            }
         }
      }
   }

   @Override
   public float breite(HudZeichner z) {
      return 24 + z.breite(String.valueOf(this.anzahl));
   }

   @Override
   public float hoehe() {
      return this.sichtbar ? 20.0F : 0.0F;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      z.rundRect(x, y, this.breite(z), 20.0F, 3.0F, -1726999520);
      if (symbol == null) {
         symbol = new ItemStack(Items.ARROW);
      }

      z.gegenstand(symbol, Math.round(x) + 2, Math.round(y) + 2);
      z.text(String.valueOf(this.anzahl), x + 20.0F, y + 6.0F, this.anzahl > 0 ? -854529 : -41107, true);
   }
}
