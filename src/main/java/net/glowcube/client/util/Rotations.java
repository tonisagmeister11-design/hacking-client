package net.glowcube.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Rotations {
   private static final int NACHLAUF = 2;
   private static boolean angefordert;
   private static double zielYaw;
   private static double zielPitch;
   private static int prioritaet = Integer.MIN_VALUE;
   private static Runnable rueckruf;
   private static boolean verstellt;
   private static float vorherYaw;
   private static float vorherPitch;
   private static int nachlauf;
   private static float serverYaw;
   private static float serverPitch;

   private Rotations() {
   }

   private static Minecraft mc() {
      return Minecraft.getInstance();
   }

   public static void rotate(double yaw, double pitch, int prioritaet, Runnable rueckruf) {
      if (angefordert && prioritaet <= Rotations.prioritaet) {
         if (rueckruf != null) {
            rueckruf.run();
         }
      } else {
         angefordert = true;
         zielYaw = yaw;
         zielPitch = pitch;
         Rotations.prioritaet = prioritaet;
         Rotations.rueckruf = rueckruf;
      }
   }

   public static void rotate(double yaw, double pitch, int prioritaet) {
      rotate(yaw, pitch, prioritaet, null);
   }

   public static void vorPaket() {
      if (mc().player == null) {
         zuruecksetzen();
      } else if (!angefordert) {
         if (nachlauf > 0) {
            nachlauf--;
            anwenden(serverYaw, serverPitch);
         }
      } else {
         Runnable auszufuehren = rueckruf;
         anwenden((float)zielYaw, (float)zielPitch);
         serverYaw = (float)zielYaw;
         serverPitch = (float)zielPitch;
         nachlauf = 2;
         angefordert = false;
         prioritaet = Integer.MIN_VALUE;
         rueckruf = null;
         if (auszufuehren != null) {
            auszufuehren.run();
         }
      }
   }

   public static void nachPaket() {
      if (verstellt && mc().player != null) {
         mc().player.setYRot(vorherYaw);
         mc().player.setXRot(vorherPitch);
         verstellt = false;
      } else {
         verstellt = false;
      }
   }

   private static void anwenden(float yaw, float pitch) {
      vorherYaw = mc().player.getYRot();
      vorherPitch = mc().player.getXRot();
      mc().player.setYRot(yaw);
      mc().player.setXRot(pitch);
      verstellt = true;
   }

   private static void zuruecksetzen() {
      angefordert = false;
      verstellt = false;
      nachlauf = 0;
      rueckruf = null;
      prioritaet = Integer.MIN_VALUE;
   }

   public static boolean dreht() {
      return angefordert || nachlauf > 0;
   }

   public static float serverYaw() {
      return dreht() ? serverYaw : (mc().player == null ? 0.0F : mc().player.getYRot());
   }

   public static float serverPitch() {
      return dreht() ? serverPitch : (mc().player == null ? 0.0F : mc().player.getXRot());
   }

   public static double getYaw(Vec3 ziel) {
      if (mc().player == null) {
         return 0.0;
      } else {
         Vec3 auge = mc().player.getEyePosition();
         return Mth.wrapDegrees(Math.toDegrees(Math.atan2(ziel.z - auge.z, ziel.x - auge.x)) - 90.0);
      }
   }

   public static double getPitch(Vec3 ziel) {
      if (mc().player == null) {
         return 0.0;
      } else {
         Vec3 auge = mc().player.getEyePosition();
         double dx = ziel.x - auge.x;
         double dy = ziel.y - auge.y;
         double dz = ziel.z - auge.z;
         double waagrecht = Math.sqrt(dx * dx + dz * dz);
         return Mth.wrapDegrees(-Math.toDegrees(Math.atan2(dy, waagrecht)));
      }
   }

   public static double getYaw(BlockPos pos) {
      return getYaw(Vec3.atCenterOf(pos));
   }

   public static double getPitch(BlockPos pos) {
      return getPitch(Vec3.atCenterOf(pos));
   }
}
