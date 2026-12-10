package net.glowcube.client.module.hud;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.glowcube.client.hud.Meldungen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class Haltbarkeit extends HudModul {
   private static final EquipmentSlot[] PLAETZE = new EquipmentSlot[]{
      EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
   };
   private final NumberSetting schwelle = this.register(new NumberSetting("Schwelle", "Ab so viel Prozent Rest wird gewarnt", 10.0, 1.0, 50.0, 1.0));
   private final BooleanSetting schuetzen = this.register(new BooleanSetting("Werkzeug schuetzen", "Mit einem fast kaputten Werkzeug nicht mehr abbauen", true));
   private final NumberSetting schutzRest = this.register(
      new NumberSetting("Schutz ab", "So viele Nutzungen bleiben uebrig, dann wird gestoppt", 5.0, 1.0, 50.0, 1.0)
   );
   private final List<String> zeilen = new ArrayList<>();
   private final Set<String> gewarnt = new HashSet<>();

   public Haltbarkeit() {
      super("Haltbarkeit", "Warnt, bevor Werkzeug oder Ruestung zerbricht", true, Category.PVP_HUD);
   }

   private static int rest(ItemStack stack) {
      return stack.getMaxDamage() - stack.getDamageValue();
   }

   @Override
   public void onTick() {
      Set<String> jetzt = new HashSet<>();

      for (EquipmentSlot platz : PLAETZE) {
         ItemStack stack = this.player().getItemBySlot(platz);
         if (!stack.isEmpty() && stack.isDamageableItem() && stack.getMaxDamage() > 0) {
            int prozent = rest(stack) * 100 / stack.getMaxDamage();
            if (prozent <= this.schwelle.get()) {
               String schluessel = platz.name() + ":" + stack.getHoverName().getString();
               jetzt.add(schluessel);
               if (!this.gewarnt.contains(schluessel)) {
                  Meldungen.melden(stack.getHoverName().getString() + " fast kaputt (" + prozent + "%)", -15043);
               }
            }
         }
      }

      this.gewarnt.retainAll(jetzt);
      this.gewarnt.addAll(jetzt);
   }

   @Override
   public boolean onBlockBreak(BlockPos pos) {
      if (!this.schuetzen.get()) {
         return false;
      } else {
         ItemStack hand = this.player().getMainHandItem();
         if (hand.isDamageableItem() && hand.getMaxDamage() > 0 && rest(hand) <= this.schutzRest.getInt()) {
            Meldungen.melden(hand.getHoverName().getString() + " geschuetzt - nicht mehr abbauen", -41107);
            return true;
         } else {
            return false;
         }
      }
   }

   @Override
   public void vorbereiten() {
      this.zeilen.clear();
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         for (EquipmentSlot platz : PLAETZE) {
            ItemStack stack = mc.player.getItemBySlot(platz);
            if (!stack.isEmpty() && stack.isDamageableItem() && stack.getMaxDamage() > 0) {
               int prozent = rest(stack) * 100 / stack.getMaxDamage();
               if (prozent <= this.schwelle.get()) {
                  this.zeilen.add("⚠ " + stack.getHoverName().getString() + " " + prozent + "%");
               }
            }
         }
      }
   }

   @Override
   public float breite(HudZeichner z) {
      float w = 40.0F;

      for (String zeile : this.zeilen) {
         w = Math.max(w, (float)(z.breite(zeile) + 8));
      }

      return w;
   }

   @Override
   public float hoehe() {
      return this.zeilen.isEmpty() ? 0.0F : this.zeilen.size() * 10 + 4;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      z.rundRect(x, y, this.breite(z), this.hoehe(), 3.0F, -1726999520);

      for (int i = 0; i < this.zeilen.size(); i++) {
         z.text(this.zeilen.get(i), x + 4.0F, y + 3.0F + i * 10, -15043, true);
      }
   }
}
