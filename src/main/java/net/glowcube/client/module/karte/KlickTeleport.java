package net.glowcube.client.module.karte;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.hud.Meldungen;
import net.glowcube.client.render.Netz;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class KlickTeleport extends Module {
   private final NumberSetting reichweite = this.register(new NumberSetting("Reichweite", "Wie weit das Ziel entfernt sein darf", 300.0, 16.0, 1000.0, 8.0));
   private boolean warUnten;

   public KlickTeleport() {
      super("Klick-Teleport", "Mittlere Maustaste teleportiert dorthin, wohin du schaust", Category.KARTE);
   }

   @Override
   public void onTick() {
      boolean unten = mc.options.keyPickItem.isDown();
      if (unten && !this.warUnten && Netz.bildschirm() == null) {
         this.springen();
      }

      this.warUnten = unten;
   }

   private void springen() {
      HitResult treffer = this.player().pick(this.reichweite.get(), 1.0F, false);
      if (treffer instanceof BlockHitResult block && treffer.getType() == Type.BLOCK) {
         BlockPos ziel = block.getBlockPos().above();
         this.player().connection.sendCommand("tp @s " + ziel.getX() + ".5 " + ziel.getY() + " " + ziel.getZ() + ".5");
         Meldungen.melden("Teleport nach " + ziel.getX() + " " + ziel.getY() + " " + ziel.getZ(), -9707382);
      } else {
         Meldungen.melden("Klick-Teleport: kein Block in Sicht", -15043);
      }
   }
}
