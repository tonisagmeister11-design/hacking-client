package net.glowcube.client.module.misc;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.matrix.MatrixClient;
import net.glowcube.client.matrix.MatrixScreen;
import net.glowcube.client.render.Netz;
import net.minecraft.network.chat.Component;

/**
 * Matrix-Hack: Welt anhalten und von oben als Karte veraendern. Braucht echte Admin-Rechte:
 * eigene Welt mit Cheats (bzw. OP als LAN-Host) oder ein Server mit dem AdminField-Plugin + OP.
 */
public final class MatrixHack extends Module {
   public MatrixHack() {
      super("Matrix-Hack", "Friert die Welt ein und oeffnet die Matrix-Karte (nur als Admin)", Category.EXPLOIT);
   }

   @Override
   public void onEnable() {
      if (mc.player == null) {
         this.setEnabledSilently(false);
         return;
      }
      if (!MatrixClient.gegenstelle()) {
         Netz.nachricht(Component.literal("§cMatrix-Hack braucht Admin: eigene Welt mit Cheats/OP oder einen Server mit AdminField-Plugin."), false);
         this.setEnabledSilently(false);
         return;
      }
      MatrixClient.hallo();
      Netz.bildschirmSetzen(new MatrixScreen(() -> this.setEnabledSilently(false)));
   }

   @Override
   public void onDisable() {
      if (Netz.bildschirm() instanceof MatrixScreen s) {
         s.onClose();
      }
   }

   @Override
   public boolean bleibtNachWeltwechsel() {
      return false;
   }
}
