package net.glowcube.client.module.hud;

import java.util.ArrayList;
import java.util.List;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.glowcube.client.mixin.LivingEntityAccessor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;

public final class TraenkeHud extends HudModul {
   private static final String[] STUFEN = new String[]{"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};
   private static final int ZEILE = 22;
   private final BooleanSetting hintergrund = this.register(new BooleanSetting("Hintergrund", "Dunkler Kasten hinter der Anzeige", true));
   private final List<String[]> zeilen = new ArrayList<>();

   public TraenkeHud() {
      super("Traenke", "Zeigt laufende Trankwirkungen mit Restzeit", true, Category.PVP_HUD);
   }

   @Override
   public void vorbereiten() {
      this.zeilen.clear();
      if (mc.player != null && mc.level != null) {
         float tickrate = mc.level.tickRateManager().tickrate();

         for (MobEffectInstance wirkung : ((LivingEntityAccessor)mc.player).glowcube$wirkungen().values()) {
            String name = Component.translatable(((MobEffect)wirkung.getEffect().value()).getDescriptionId()).getString();
            int stufe = wirkung.getAmplifier();
            name = name + (stufe >= 0 && stufe < STUFEN.length ? STUFEN[stufe] : " " + (stufe + 1));
            String zeit = MobEffectUtil.formatDuration(wirkung, 1.0F, tickrate).getString();
            this.zeilen.add(new String[]{name, zeit});
         }
      }
   }

   @Override
   public float breite(HudZeichner z) {
      float w = 0.0F;

      for (String[] zeile : this.zeilen) {
         w = Math.max(w, (float)Math.max(z.breite(zeile[0]), z.breite(zeile[1])));
      }

      return w + 8.0F;
   }

   @Override
   public float hoehe() {
      return this.zeilen.size() * 22;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      if (!this.zeilen.isEmpty()) {
         if (this.hintergrund.get()) {
            z.rundRect(x, y, this.breite(z), this.hoehe(), 3.0F, -1726999520);
         }

         for (int i = 0; i < this.zeilen.size(); i++) {
            float zy = y + 2.0F + i * 22;
            z.text(this.zeilen.get(i)[0], x + 4.0F, zy, -854529, true);
            z.text(this.zeilen.get(i)[1], x + 4.0F, zy + 10.0F, -7695444, true);
         }
      }
   }
}
