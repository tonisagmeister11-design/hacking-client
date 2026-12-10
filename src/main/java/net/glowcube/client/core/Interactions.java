package net.glowcube.client.core;

import net.glowcube.client.GlowCubeClient;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;

public final class Interactions {
   private Interactions() {
   }

   public static boolean blockBreak(BlockPos pos) {
      ModuleManager modules = GlowCubeClient.modules();
      if (modules == null) {
         return false;
      } else {
         try {
            return modules.onBlockBreak(pos);
         } catch (Throwable var3) {
            GlowCubeClient.LOGGER.error("Fehler beim Abbau-Haken", var3);
            return false;
         }
      }
   }

   public static boolean blockUse(BlockHitResult treffer, InteractionHand hand) {
      ModuleManager modules = GlowCubeClient.modules();
      if (modules == null) {
         return false;
      } else {
         try {
            return modules.onBlockUse(treffer, hand);
         } catch (Throwable var4) {
            GlowCubeClient.LOGGER.error("Fehler beim Block-Haken", var4);
            return false;
         }
      }
   }

   public static boolean entityAttack(Entity ziel) {
      ModuleManager modules = GlowCubeClient.modules();
      if (modules == null) {
         return false;
      } else {
         try {
            return modules.onEntityAttack(ziel);
         } catch (Throwable var3) {
            GlowCubeClient.LOGGER.error("Fehler beim Schlag-Haken", var3);
            return false;
         }
      }
   }

   public static boolean entityUse(Entity ziel, InteractionHand hand) {
      ModuleManager modules = GlowCubeClient.modules();
      if (modules == null) {
         return false;
      } else {
         try {
            return modules.onEntityUse(ziel, hand);
         } catch (Throwable var4) {
            GlowCubeClient.LOGGER.error("Fehler beim Wesen-Haken", var4);
            return false;
         }
      }
   }
}
