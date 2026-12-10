package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.BlockUtils;
import net.glowcube.client.util.FindItemResult;
import net.glowcube.client.util.InvUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.FallingBlock;

public final class AntiVoid extends Module {
   private final ModeSetting modus = this.register(new ModeSetting("Modus", "Wann der Rettungsblock kommt", "Nur Leere", "Nur Leere", "Jeder Sturz"));
   private final NumberSetting fallhoehe = this.register(
      new NumberSetting("Fallhoehe", "Ab so vielen Bloecken Fall greift \"Jeder Sturz\"", 5.0, 2.0, 30.0, 1.0)
   );

   public AntiVoid() {
      super("AntiVoid", "Setzt einen Block unter dich, wenn du ins Leere faellst", Category.MOVEMENT);
   }

   @Override
   public void onTick() {
      if (!this.player().onGround() && !this.player().isFallFlying() && !this.player().getAbilities().flying && !(this.player().getDeltaMovement().y >= 0.0)) {
         boolean leere = this.nichtsDarunter();
         if (this.modus.is("Nur Leere") ? leere : leere || !(this.player().fallDistance < this.fallhoehe.get())) {
            BlockPos ziel = this.player().blockPosition().below();
            if (ziel.getY() >= this.level().getMinY()) {
               FindItemResult block = InvUtils.findeInHotbar(
                  stack -> stack.getItem() instanceof BlockItem item
                     && !(item.getBlock() instanceof FallingBlock)
                     && item.getBlock().defaultBlockState().isCollisionShapeFullBlock(this.level(), ziel)
               );
               if (block.found()) {
                  if (BlockUtils.setzen(ziel, block, true, 100, true, false) && leere) {
                     this.player().setDeltaMovement(0.0, 0.0, 0.0);
                  }
               }
            }
         }
      }
   }

   private boolean nichtsDarunter() {
      MutableBlockPos pos = this.player().blockPosition().mutable();
      int unten = this.level().getMinY();

      for (int y = pos.getY() - 1; y >= unten; y--) {
         pos.setY(y);
         if (!this.level().getBlockState(pos).isAir()) {
            return false;
         }
      }

      return true;
   }
}
