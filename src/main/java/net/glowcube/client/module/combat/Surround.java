package net.glowcube.client.module.combat;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.BlockUtils;
import net.glowcube.client.util.FindItemResult;
import net.glowcube.client.util.Ids;
import net.glowcube.client.util.InvUtils;
import net.minecraft.core.BlockPos;

public final class Surround extends Module {
   private final NumberSetting jeTick = this.register(new NumberSetting("Je Tick", "Wie viele Bloecke pro Tick gesetzt werden", 2.0, 1.0, 8.0, 1.0));
   private final BooleanSetting zentrieren = this.register(new BooleanSetting("Zentrieren", "Beim Einschalten in die Blockmitte stellen", true));
   private final BooleanSetting drunter = this.register(new BooleanSetting("Boden", "Auch den Block unter den Fuessen setzen", true));
   private final BooleanSetting springenAus = this.register(new BooleanSetting("Aus beim Springen", "Ausschalten, sobald man die Stelle verlaesst", true));
   private final BooleanSetting drehen = this.register(new BooleanSetting("Drehen", "Zum Setzen hinschauen (fuer Anticheats)", true));
   private double startY;
   private BlockPos start;
   private boolean fehlt;

   public Surround() {
      super("Surround", "Mauert die Fuesse mit Obsidian ein", Category.COMBAT);
   }

   @Override
   public void onEnable() {
      if (this.inGame()) {
         if (this.zentrieren.get()) {
            this.player().setPos(Math.floor(this.player().getX()) + 0.5, this.player().getY(), Math.floor(this.player().getZ()) + 0.5);
            this.player().setDeltaMovement(0.0, this.player().getDeltaMovement().y, 0.0);
         }

         this.startY = this.player().getY();
         this.start = this.player().blockPosition();
      }
   }

   @Override
   public void onTick() {
      if (this.start == null) {
         this.onEnable();
      }

      if (!this.springenAus.get() || !(Math.abs(this.player().getY() - this.startY) > 0.6) && this.player().blockPosition().equals(this.start)) {
         FindItemResult block = InvUtils.findeInHotbar(stack -> {
            String id = Ids.item(stack);
            return id.equals("obsidian") || id.equals("crying_obsidian") || id.equals("ender_chest");
         });
         this.fehlt = !block.found();
         if (!this.fehlt) {
            BlockPos fuss = this.player().blockPosition();
            BlockPos[] stellen = this.drunter.get()
               ? new BlockPos[]{fuss.below(), fuss.north(), fuss.south(), fuss.east(), fuss.west()}
               : new BlockPos[]{fuss.north(), fuss.south(), fuss.east(), fuss.west()};
            int gesetzt = 0;

            for (BlockPos stelle : stellen) {
               if (this.level().getBlockState(stelle).canBeReplaced() && BlockUtils.setzen(stelle, block, this.drehen.get(), 50, true, true)) {
                  if (++gesetzt >= this.jeTick.getInt()) {
                     return;
                  }
               }
            }
         }
      } else {
         this.setEnabled(false);
      }
   }

   @Override
   public String hudSuffix() {
      return this.fehlt ? "kein Obsidian" : null;
   }
}
