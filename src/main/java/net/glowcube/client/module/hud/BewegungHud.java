package net.glowcube.client.module.hud;

import net.glowcube.client.core.Category;
import net.glowcube.client.hud.TextHudModul;

public final class BewegungHud extends TextHudModul {
   public BewegungHud() {
      super("Bewegung", "Zeigt, ob du schleichst oder sprintest", Category.PVP_HUD);
   }

   @Override
   protected String text() {
      if (mc.player == null) {
         return "";
      } else if (mc.options.keyShift.isDown()) {
         return "Schleichen (Taste)";
      } else if (mc.player.isShiftKeyDown()) {
         return "Schleichen";
      } else if (mc.options.keySprint.isDown()) {
         return "Sprinten (Taste)";
      } else {
         return mc.player.isSprinting() ? "Sprinten" : "";
      }
   }
}
