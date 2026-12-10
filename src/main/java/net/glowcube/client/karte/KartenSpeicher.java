package net.glowcube.client.karte;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor;

public final class KartenSpeicher {
   private static final int BUDGET = 6000;
   private static final long ALTER_MS = 4000L;
   private static final long START = System.currentTimeMillis();
   private static final Long2LongOpenHashMap SPEICHER = new Long2LongOpenHashMap();
   private static Object welt;
   private static boolean hoehlenModus;
   private static int hoehlenY;
   private static int budget;

   private KartenSpeicher() {
   }

   public static void neuesBild(boolean hoehle, int spielerY) {
      Minecraft mc = Minecraft.getInstance();
      budget = 6000;
      if (mc.level != welt || hoehle != hoehlenModus || hoehle && Math.abs(spielerY - hoehlenY) > 6 || SPEICHER.size() > 400000) {
         SPEICHER.clear();
         welt = mc.level;
         hoehlenModus = hoehle;
         hoehlenY = spielerY;
      }
   }

   public static boolean unterDecke() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.level != null && !mc.level.canSeeSky(mc.player.blockPosition().above());
   }

   private static long schluessel(int x, int z) {
      return x & 4294967295L | (long)z << 32;
   }

   public static int farbe(int x, int z) {
      long eintrag = eintrag(x, z);
      if (eintrag == -1L) {
         return -1;
      } else {
         int rgb = (int)(eintrag & 16777215L);
         int hoehe = hoehe(eintrag);
         long norden = eintrag(x, z - 1);
         int faktor = 220;
         if (norden != -1L) {
            int hn = hoehe(norden);
            faktor = hoehe > hn ? 255 : (hoehe < hn ? 180 : 220);
         }

         int r = (rgb >> 16 & 0xFF) * faktor / 255;
         int g = (rgb >> 8 & 0xFF) * faktor / 255;
         int b = (rgb & 0xFF) * faktor / 255;
         return r << 16 | g << 8 | b;
      }
   }

   private static int hoehe(long eintrag) {
      return (int)(eintrag >> 24 & 65535L) - 4096;
   }

   private static long eintrag(int x, int z) {
      long k = schluessel(x, z);
      long jetzt = System.currentTimeMillis() - START >> 6 & 16777215L;
      long alt = SPEICHER.getOrDefault(k, -1L);
      if (alt != -1L && alt >= 0L && (jetzt - (alt >>> 40)) * 64L < 4000L) {
         return alt & 1099511627775L;
      } else if (budget <= 0) {
         return alt == -1L ? -1L : alt & 1099511627775L;
      } else {
         budget--;
         long neu = lesen(x, z);
         if (neu == -1L) {
            SPEICHER.remove(k);
            return -1L;
         } else {
            SPEICHER.put(k, jetzt << 40 | neu);
            return neu;
         }
      }
   }

   private static long lesen(int x, int z) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null && level.hasChunk(x >> 4, z >> 4)) {
         MutableBlockPos pos = new MutableBlockPos();
         int unten = level.getMinY();
         int y;
         if (hoehlenModus) {
            y = hoehlenY + 1;
            boolean luftDarueber = false;

            int grenze;
            for (grenze = Math.max(unten, hoehlenY - 40); y >= grenze; y--) {
               pos.set(x, y, z);
               boolean luft = level.getBlockState(pos).isAir();
               if (!luft && luftDarueber) {
                  break;
               }

               luftDarueber = luft;
            }

            if (y < grenze) {
               return (long)(hoehlenY + 4096) << 24;
            }
         } else {
            y = level.getHeight(Types.WORLD_SURFACE, x, z) - 1;
         }

         for (int i = 0; i < 16 && y >= unten; y--) {
            pos.set(x, y, z);
            BlockState zustand = level.getBlockState(pos);
            MapColor farbe = zustand.getMapColor(level, pos);
            if (farbe != MapColor.NONE) {
               int rgb = farbe.col;
               if (!zustand.getFluidState().isEmpty()) {
                  int tiefe = 0;
                  MutableBlockPos drunter = new MutableBlockPos(x, y - 1, z);

                  while (tiefe < 12 && !level.getBlockState(drunter).getFluidState().isEmpty()) {
                     tiefe++;
                     drunter.move(0, -1, 0);
                  }

                  int f = 255 - tiefe * 9;
                  rgb = (rgb >> 16 & 0xFF) * f / 255 << 16 | (rgb >> 8 & 0xFF) * f / 255 << 8 | (rgb & 0xFF) * f / 255;
               }

               return (long)(y + 4096) << 24 | rgb & 16777215;
            }

            i++;
         }

         return (long)(y + 4096) << 24;
      } else {
         return -1L;
      }
   }
}
