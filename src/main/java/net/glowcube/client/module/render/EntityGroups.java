package net.glowcube.client.module.render;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;

final class EntityGroups {
   static final int PLAYER = -45715;
   static final int HOSTILE = -24763;
   static final int PASSIVE = -12848940;
   static final int ITEM = -8403713;

   private EntityGroups() {
   }

   static int colorFor(Entity entity, boolean players, boolean hostile, boolean passive, boolean items) {
      if (entity instanceof Player) {
         return players ? -45715 : 0;
      } else if (entity instanceof Monster) {
         return hostile ? -24763 : 0;
      } else if (entity instanceof Animal) {
         return passive ? -12848940 : 0;
      } else if (entity instanceof ItemEntity) {
         return items ? -8403713 : 0;
      } else {
         return 0;
      }
   }
}
