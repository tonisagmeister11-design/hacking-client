package net.glowcube.client.module.hud;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class RuestungHud extends HudModul {
   private static final EquipmentSlot[] PLAETZE = new EquipmentSlot[]{
      EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
   };
   private static final int ZEILE = 20;
   private final BooleanSetting hand = this.register(new BooleanSetting("Hand", "Auch den Gegenstand in der Hand zeigen", true));
   private final BooleanSetting zahl = this.register(new BooleanSetting("Haltbarkeit als Zahl", "Verbleibende Haltbarkeit neben dem Gegenstand", true));
   private final BooleanSetting hintergrund = this.register(new BooleanSetting("Hintergrund", "Dunkler Kasten hinter der Anzeige", true));
   private final ItemStack[] stapel = new ItemStack[PLAETZE.length];

   public RuestungHud() {
      super("Ruestung", "Zeigt Ruestung und Hand mit Haltbarkeit", true, Category.PVP_HUD);
   }

   private int anzahl() {
      return this.hand.get() ? PLAETZE.length : PLAETZE.length - 1;
   }

   @Override
   public void vorbereiten() {
      for (int i = 0; i < PLAETZE.length; i++) {
         this.stapel[i] = mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(PLAETZE[i]);
      }
   }

   private static String haltbarkeit(ItemStack s) {
      return s != null && !s.isEmpty() && s.getMaxDamage() > 0 ? String.valueOf(s.getMaxDamage() - s.getDamageValue()) : "";
   }

   private static int farbe(ItemStack s) {
      if (s.getMaxDamage() <= 0) {
         return -854529;
      } else {
         float rest = 1.0F - (float)s.getDamageValue() / s.getMaxDamage();
         return rest > 0.5F ? -10493023 : (rest > 0.2F ? -15043 : -41107);
      }
   }

   @Override
   public float breite(HudZeichner z) {
      float text = 0.0F;
      if (this.zahl.get()) {
         for (int i = 0; i < this.anzahl(); i++) {
            text = Math.max(text, (float)z.breite(haltbarkeit(this.stapel[i])));
         }
      }

      return 20.0F + (text > 0.0F ? text + 4.0F : 0.0F);
   }

   @Override
   public float hoehe() {
      return this.anzahl() * 20;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      if (this.hintergrund.get()) {
         z.rundRect(x, y, this.breite(z), this.hoehe(), 3.0F, -1726999520);
      }

      for (int i = 0; i < this.anzahl(); i++) {
         ItemStack s = this.stapel[i];
         if (s != null && !s.isEmpty()) {
            int ix = Math.round(x) + 2;
            int iy = Math.round(y) + i * 20 + 2;
            z.gegenstand(s, ix, iy);
            if (this.zahl.get()) {
               String text = haltbarkeit(s);
               if (!text.isEmpty()) {
                  z.text(text, ix + 20, iy + 4, farbe(s), true);
               }
            }
         }
      }
   }
}
