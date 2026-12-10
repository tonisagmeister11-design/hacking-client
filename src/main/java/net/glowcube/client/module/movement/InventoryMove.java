package net.glowcube.client.module.movement;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.render.Netz;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

public final class InventoryMove extends Module {
   private final BooleanSetting pfeiltasten = this.register(
      new BooleanSetting("Pfeiltasten drehen", "Mit den Pfeiltasten umsehen, solange ein Fenster offen ist", true)
   );
   private final NumberSetting drehTempo = this.register(new NumberSetting("Drehtempo", "Grad je Tick beim Umsehen mit den Pfeiltasten", 5.0, 1.0, 20.0, 1.0));
   private boolean warOffen;

   public InventoryMove() {
      super("InventoryMove", "Laufen mit offenem Inventar oder offener Kiste", Category.MOVEMENT);
   }

   private KeyMapping[] tasten() {
      return new KeyMapping[]{mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump, mc.options.keySprint};
   }

   @Override
   public void onTick() {
      Screen fenster = Netz.bildschirm();
      boolean passt = fenster instanceof AbstractContainerScreen && !fenster.getClass().getSimpleName().contains("Creative");
      if (!passt) {
         if (this.warOffen) {
            for (KeyMapping taste : this.tasten()) {
               taste.setDown(unten(taste));
            }

            this.warOffen = false;
         }
      } else {
         this.warOffen = true;

         for (KeyMapping taste : this.tasten()) {
            taste.setDown(unten(taste));
         }

         if (this.pfeiltasten.get()) {
            float d = this.drehTempo.getFloat();
            if (Netz.tasteUnten(262)) {
               this.player().setYRot(this.player().getYRot() + d);
            }

            if (Netz.tasteUnten(263)) {
               this.player().setYRot(this.player().getYRot() - d);
            }

            if (Netz.tasteUnten(264)) {
               this.player().setXRot(Math.min(90.0F, this.player().getXRot() + d));
            }

            if (Netz.tasteUnten(265)) {
               this.player().setXRot(Math.max(-90.0F, this.player().getXRot() - d));
            }
         }
      }
   }

   private static boolean unten(KeyMapping taste) {
      try {
         Key key = InputConstants.getKey(taste.saveString());
         return !key.getType().name().contains("MOUSE") && Netz.tasteUnten(key.getValue());
      } catch (Exception var2) {
         return false;
      }
   }
}
