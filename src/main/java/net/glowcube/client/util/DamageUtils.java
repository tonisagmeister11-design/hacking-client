package net.glowcube.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class DamageUtils {
   private DamageUtils() {
   }

   private static Minecraft mc() {
      return Minecraft.getInstance();
   }

   public static float kristallSchaden(LivingEntity ziel, Vec3 ort) {
      return explosionsSchaden(ziel, ort, 12.0F);
   }

   public static float bettSchaden(LivingEntity ziel, Vec3 ort) {
      return explosionsSchaden(ziel, ort, 10.0F);
   }

   public static float explosionsSchaden(LivingEntity ziel, Vec3 ort, float staerke) {
      if (ziel != null && mc().level != null) {
         Vec3 stelle = ziel.position();
         double abstand = stelle.distanceTo(ort);
         if (abstand > staerke) {
            return 0.0F;
         } else {
            double sichtbar = sichtbarkeit(ort, ziel.getBoundingBox());
            double anteil = (1.0 - abstand / staerke) * sichtbar;
            float roh = (int)((anteil * anteil + anteil) / 2.0 * 7.0 * staerke + 1.0);
            return abzuege(roh, ziel, mc().level.damageSources().explosion(null, null));
         }
      } else {
         return 0.0F;
      }
   }

   private static double sichtbarkeit(Vec3 quelle, AABB kasten) {
      double dx = kasten.maxX - kasten.minX;
      double dy = kasten.maxY - kasten.minY;
      double dz = kasten.maxZ - kasten.minZ;
      double sx = 1.0 / (dx * 2.0 + 1.0);
      double sy = 1.0 / (dy * 2.0 + 1.0);
      double sz = 1.0 / (dz * 2.0 + 1.0);
      if (!(sx <= 0.0) && !(sy <= 0.0) && !(sz <= 0.0)) {
         double versatzX = (1.0 - Math.floor(1.0 / sx) * sx) * 0.5;
         double versatzZ = (1.0 - Math.floor(1.0 / sz) * sz) * 0.5;
         sx *= dx;
         sy *= dy;
         sz *= dz;
         int frei = 0;
         int gesamt = 0;

         for (double x = kasten.minX + versatzX; x <= kasten.maxX + versatzX; x += sx) {
            for (double y = kasten.minY; y <= kasten.maxY; y += sy) {
               for (double z = kasten.minZ + versatzZ; z <= kasten.maxZ + versatzZ; z += sz) {
                  if (!verdeckt(new Vec3(x, y, z), quelle)) {
                     frei++;
                  }

                  gesamt++;
               }
            }
         }

         return gesamt == 0 ? 0.0 : (double)frei / gesamt;
      } else {
         return 0.0;
      }
   }

   private static boolean verdeckt(Vec3 von, Vec3 nach) {
      BlockHitResult treffer = mc().level.clip(new ClipContext(von, nach, Block.COLLIDER, Fluid.NONE, mc().player));
      if (treffer.getType() == Type.MISS) {
         return false;
      } else {
         BlockState zustand = mc().level.getBlockState(treffer.getBlockPos());
         return zustand.getBlock().getExplosionResistance() >= 600.0F;
      }
   }

   public static float fallSchaden(LivingEntity wesen) {
      if (mc().level == null) {
         return 0.0F;
      } else if (wesen instanceof Player spieler && spieler.getAbilities().flying) {
         return 0.0F;
      } else if (!wesen.hasEffect(MobEffects.SLOW_FALLING) && !wesen.hasEffect(MobEffects.LEVITATION)) {
         int boden = mc().level.getHeight(Types.MOTION_BLOCKING, wesen.getBlockX(), wesen.getBlockZ());
         if (wesen.getBlockY() >= boden) {
            return fallAbzuege(wesen, boden);
         } else {
            BlockHitResult treffer = mc()
               .level
               .clip(new ClipContext(wesen.position(), new Vec3(wesen.getX(), mc().level.getMinY(), wesen.getZ()), Block.COLLIDER, Fluid.WATER, wesen));
            return treffer.getType() == Type.MISS ? 0.0F : fallAbzuege(wesen, treffer.getBlockPos().getY());
         }
      } else {
         return 0.0F;
      }
   }

   private static float fallAbzuege(LivingEntity wesen, int boden) {
      int hoehe = (int)(wesen.getY() - boden + wesen.fallDistance - 3.0);
      MobEffectInstance sprungkraft = wesen.getEffect(MobEffects.JUMP_BOOST);
      if (sprungkraft != null) {
         hoehe -= sprungkraft.getAmplifier() + 1;
      }

      return hoehe <= 0 ? 0.0F : abzuege(hoehe, wesen, mc().level.damageSources().fall());
   }

   public static float abzuege(float schaden, Entity wesen, DamageSource quelle) {
      if (quelle.scalesWithDifficulty()) {
         switch (mc().level.getDifficulty()) {
            case EASY:
               schaden = Math.min(schaden / 2.0F + 1.0F, schaden);
               break;
            case HARD:
               schaden *= 1.5F;
         }
      }

      if (wesen instanceof LivingEntity lebend) {
         schaden = CombatRules.getDamageAfterAbsorb(
            lebend, schaden, quelle, (float)Math.floor(lebend.getAttributeValue(Attributes.ARMOR)), (float)lebend.getAttributeValue(Attributes.ARMOR_TOUGHNESS)
         );
         schaden = resistenz(lebend, schaden);
      }

      return Math.max(schaden, 0.0F);
   }

   private static float resistenz(LivingEntity wesen, float schaden) {
      MobEffectInstance wirkung = wesen.getEffect(MobEffects.RESISTANCE);
      if (wirkung != null) {
         int stufe = wirkung.getAmplifier() + 1;
         schaden *= 1.0F - stufe * 0.2F;
      }

      return Math.max(schaden, 0.0F);
   }
}
