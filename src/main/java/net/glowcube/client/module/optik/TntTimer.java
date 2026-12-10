package net.glowcube.client.module.optik;

import java.util.Locale;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;

public final class TntTimer extends Module {
   public TntTimer() {
      super("TNT-Timer", "Zeigt ueber gezuendetem TNT die Restzeit bis zur Explosion", Category.OPTIK);
   }

   @Override
   public void onTick() {
      if (mc.level != null) {
         for (Entity wesen : mc.level.entitiesForRendering()) {
            if (wesen instanceof PrimedTnt tnt) {
               float sekunden = tnt.getFuse() / 20.0F;
               ChatFormatting farbe = sekunden > 3.0F ? ChatFormatting.GREEN : (sekunden > 1.5F ? ChatFormatting.YELLOW : ChatFormatting.RED);
               tnt.setCustomName(Component.literal(String.format(Locale.ROOT, "%.2f", sekunden)).withStyle(farbe));
               tnt.setCustomNameVisible(true);
            }
         }
      }
   }

   @Override
   public void onDisable() {
      if (mc.level != null) {
         for (Entity wesen : mc.level.entitiesForRendering()) {
            if (wesen instanceof PrimedTnt tnt) {
               tnt.setCustomName(null);
               tnt.setCustomNameVisible(false);
            }
         }
      }
   }
}
