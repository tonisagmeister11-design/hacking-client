package net.glowcube.client.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

final class AgentKiste {
   private AgentKiste() {
   }

   static boolean istKiste(ServerLevel welt, BlockPos pos) {
      return welt.isLoaded(pos) && welt.getBlockEntity(pos) instanceof Container;
   }

   private static List<Container> behaelter(ServerLevel welt, BlockPos pos) {
      List<Container> liste = new ArrayList<>();
      BlockEntity be = welt.getBlockEntity(pos);
      if (be instanceof Container c) {
         liste.add(c);
      }

      if (be instanceof ChestBlockEntity) {
         for (Direction d : Plane.HORIZONTAL) {
            if (welt.getBlockEntity(pos.relative(d)) instanceof ChestBlockEntity nachbar) {
               liste.add(nachbar);
            }
         }
      }

      return liste;
   }

   static int einlagern(ServerLevel welt, BlockPos pos, SimpleContainer lager, Predicate<ItemStack> behalten) {
      List<Container> ziele = behaelter(welt, pos);
      if (ziele.isEmpty()) {
         return -1;
      } else {
         int bewegt = 0;

         for (int i = 0; i < lager.getContainerSize(); i++) {
            ItemStack stapel = lager.getItem(i);
            if (!stapel.isEmpty() && !behalten.test(stapel)) {
               int vorher = stapel.getCount();

               for (Container c : ziele) {
                  einfuellen(c, stapel);
                  if (stapel.isEmpty()) {
                     break;
                  }
               }

               bewegt += vorher - stapel.getCount();
               lager.setItem(i, stapel.isEmpty() ? ItemStack.EMPTY : stapel);
            }
         }

         for (Container cx : ziele) {
            cx.setChanged();
         }

         lager.setChanged();
         return bewegt;
      }
   }

   private static void einfuellen(Container c, ItemStack stapel) {
      for (int i = 0; i < c.getContainerSize() && !stapel.isEmpty(); i++) {
         ItemStack dort = c.getItem(i);
         if (!dort.isEmpty() && ItemStack.isSameItemSameComponents(dort, stapel)) {
            int platz = Math.min(dort.getMaxStackSize(), c.getMaxStackSize()) - dort.getCount();
            if (platz > 0) {
               int n = Math.min(platz, stapel.getCount());
               dort.grow(n);
               stapel.shrink(n);
            }
         }
      }

      for (int ix = 0; ix < c.getContainerSize() && !stapel.isEmpty(); ix++) {
         if (c.getItem(ix).isEmpty() && c.canPlaceItem(ix, stapel)) {
            c.setItem(ix, stapel.copy());
            stapel.setCount(0);
         }
      }
   }

   static int anzahl(SimpleContainer lager) {
      int n = 0;

      for (int i = 0; i < lager.getContainerSize(); i++) {
         n += lager.getItem(i).getCount();
      }

      return n;
   }
}
