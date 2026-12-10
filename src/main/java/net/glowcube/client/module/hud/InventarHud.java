package net.glowcube.client.module.hud;

import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.minecraft.world.item.ItemStack;

public final class InventarHud extends HudModul {
   private static final int FELD = 18;

   public InventarHud() {
      super("Inventar", "Zeigt dein Inventar dauerhaft am Bildschirmrand", false);
   }

   @Override
   public float breite(HudZeichner z) {
      return 164.0F;
   }

   @Override
   public float hoehe() {
      return 56.0F;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      z.rundRect(x, y, this.breite(z), this.hoehe(), 3.0F, -1726999520);
      if (mc.player != null) {
         for (int reihe = 0; reihe < 3; reihe++) {
            for (int spalte = 0; spalte < 9; spalte++) {
               int fx = Math.round(x) + 1 + spalte * 18;
               int fy = Math.round(y) + 1 + reihe * 18;
               z.rect(fx + 1, fy + 1, 16.0F, 16.0F, 872415231);
               ItemStack s = mc.player.getInventory().getItem(9 + reihe * 9 + spalte);
               if (!s.isEmpty()) {
                  z.gegenstand(s, fx + 1, fy + 1);
               }
            }
         }
      }
   }
}
