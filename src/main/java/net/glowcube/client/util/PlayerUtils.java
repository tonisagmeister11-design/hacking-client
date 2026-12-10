package net.glowcube.client.util;

import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.module.movement.NoFall;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class PlayerUtils {
   private PlayerUtils() {
   }

   private static Minecraft mc() {
      return Minecraft.getInstance();
   }

   public static boolean istInBewegung() {
      return mc().player != null && (mc().player.zza != 0.0F || mc().player.xxa != 0.0F);
   }

   public static double abstandQuadrat(BlockPos pos) {
      return mc().player == null ? Double.MAX_VALUE : mc().player.position().distanceToSqr(Vec3.atCenterOf(pos));
   }

   public static boolean istImLoch(boolean auchDoppelt) {
      if (mc().player != null && mc().level != null) {
         BlockPos pos = mc().player.blockPosition();
         int luecken = 0;

         for (Direction seite : Direction.values()) {
            if (seite != Direction.UP) {
               BlockState zustand = mc().level.getBlockState(pos.relative(seite));
               if (zustand.getBlock().getExplosionResistance() < 600.0F) {
                  if (!auchDoppelt || seite == Direction.DOWN) {
                     return false;
                  }

                  luecken++;

                  for (Direction weiter : Direction.values()) {
                     if (weiter != seite.getOpposite() && weiter != Direction.UP) {
                        BlockState daneben = mc().level.getBlockState(pos.relative(seite).relative(weiter));
                        if (daneben.getBlock().getExplosionResistance() < 600.0F) {
                           return false;
                        }
                     }
                  }
               }
            }
         }

         return luecken <= 1;
      } else {
         return false;
      }
   }

   public static float moeglicherSchaden(boolean explosionen, boolean fall) {
      if (mc().player != null && mc().level != null) {
         float schlimmstes = 0.0F;
         if (explosionen) {
            for (Entity wesen : mc().level.entitiesForRendering()) {
               if (wesen instanceof EndCrystal) {
                  float schaden = DamageUtils.kristallSchaden(mc().player, wesen.position());
                  if (schaden > schlimmstes) {
                     schlimmstes = schaden;
                  }
               }
            }

            if (!mc().level.dimension().equals(Level.OVERWORLD)) {
               int chunkX = mc().player.blockPosition().getX() >> 4;
               int chunkZ = mc().player.blockPosition().getZ() >> 4;

               for (int dx = -1; dx <= 1; dx++) {
                  for (int dz = -1; dz <= 1; dz++) {
                     if (mc().level.getChunkSource().hasChunk(chunkX + dx, chunkZ + dz)) {
                        for (BlockEntity blockEntity : mc().level.getChunk(chunkX + dx, chunkZ + dz).getBlockEntities().values()) {
                           if (blockEntity.getBlockState().getBlock() instanceof BedBlock) {
                              BlockPos pos = blockEntity.getBlockPos();
                              float schaden = DamageUtils.bettSchaden(mc().player, new Vec3(pos.getX(), pos.getY(), pos.getZ()));
                              if (schaden > schlimmstes) {
                                 schlimmstes = schaden;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         if (fall && mc().player.fallDistance > 3.0) {
            boolean noFallAn = GlowCubeClient.modules() != null && GlowCubeClient.modules().get(NoFall.class).isEnabled();
            if (!noFallAn) {
               float schaden = DamageUtils.fallSchaden(mc().player);
               if (schaden > schlimmstes) {
                  schlimmstes = schaden;
               }
            }
         }

         return schlimmstes;
      } else {
         return 0.0F;
      }
   }

   public static float lebenGesamt(LivingEntity wesen) {
      return wesen.getHealth() + wesen.getAbsorptionAmount();
   }
}
