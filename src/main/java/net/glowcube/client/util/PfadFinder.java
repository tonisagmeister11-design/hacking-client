package net.glowcube.client.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class PfadFinder {
   private static final int KNOTEN_BUDGET = 6000;
   private static final int MAX_RADIUS = 64;
   private static final int MAX_HOEHE = 48;
   private static final int MAX_FALL = 3;
   private static final int[][] RICHTUNGEN = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

   private PfadFinder() {
   }

   private static Minecraft mc() {
      return Minecraft.getInstance();
   }

   public static List<BlockPos> finde(BlockPos start, BlockPos ziel) {
      try {
         return suche(start, ziel);
      } catch (RuntimeException var3) {
         return List.of();
      }
   }

   private static List<BlockPos> suche(BlockPos start, BlockPos ziel) {
      if (mc().level == null) {
         return List.of();
      } else {
         BlockPos zielSteh = standflaecheNahe(ziel);
         long startKey = start.asLong();
         long zielKey = zielSteh.asLong();
         Map<Long, Double> beste = new HashMap<>();
         Map<Long, Long> herkunft = new HashMap<>();
         PriorityQueue<PfadFinder.Knoten> offen = new PriorityQueue<>(Comparator.comparingDouble(PfadFinder.Knoten::f));
         beste.put(startKey, 0.0);
         offen.add(new PfadFinder.Knoten(startKey, 0.0, heuristik(start, zielSteh)));
         long naehester = startKey;
         double naehesteHeur = heuristik(start, zielSteh);
         int ausgebaut = 0;

         while (!offen.isEmpty() && ausgebaut < 6000) {
            PfadFinder.Knoten k = offen.poll();
            if (!(k.g() > beste.getOrDefault(k.pos(), Double.MAX_VALUE))) {
               if (k.pos() == zielKey) {
                  return zusammenbauen(herkunft, k.pos());
               }

               ausgebaut++;
               BlockPos p = BlockPos.of(k.pos());

               for (long nachbar : nachbarn(p, start)) {
                  double neu = k.g() + kosten(p, BlockPos.of(nachbar));
                  if (neu < beste.getOrDefault(nachbar, Double.MAX_VALUE)) {
                     beste.put(nachbar, neu);
                     herkunft.put(nachbar, k.pos());
                     double h = heuristik(BlockPos.of(nachbar), zielSteh);
                     offen.add(new PfadFinder.Knoten(nachbar, neu, neu + h));
                     if (h < naehesteHeur) {
                        naehesteHeur = h;
                        naehester = nachbar;
                     }
                  }
               }
            }
         }

         return naehester != startKey ? zusammenbauen(herkunft, naehester) : List.of();
      }
   }

   private static List<BlockPos> zusammenbauen(Map<Long, Long> herkunft, long ende) {
      List<BlockPos> weg = new ArrayList<>();
      long jetzt = ende;

      while (herkunft.containsKey(jetzt)) {
         weg.add(BlockPos.of(jetzt));
         jetzt = herkunft.get(jetzt);
      }

      Collections.reverse(weg);
      return weg;
   }

   private static double heuristik(BlockPos p, BlockPos ziel) {
      double dx = p.getX() - ziel.getX();
      double dy = p.getY() - ziel.getY();
      double dz = p.getZ() - ziel.getZ();
      return Math.sqrt(dx * dx + dy * dy + dz * dz) * 1.2;
   }

   private static double kosten(BlockPos von, BlockPos nach) {
      int dy = nach.getY() - von.getY();
      int waagrecht = Math.abs(nach.getX() - von.getX()) + Math.abs(nach.getZ() - von.getZ());
      double kosten = waagrecht;
      if (dy > 0) {
         kosten++;
      } else if (dy < 0) {
         kosten += 0.3 * -dy;
      }

      return kosten;
   }

   private static List<Long> nachbarn(BlockPos p, BlockPos start) {
      List<Long> aus = new ArrayList<>(8);
      boolean kopfFrei = passierbar(p.above().above());

      for (int[] r : RICHTUNGEN) {
         int nx = p.getX() + r[0];
         int nz = p.getZ() + r[1];
         BlockPos eben = new BlockPos(nx, p.getY(), nz);
         if (standbar(eben)) {
            hinzu(aus, eben, start);
         } else {
            BlockPos hoch = new BlockPos(nx, p.getY() + 1, nz);
            if (kopfFrei && standbar(hoch)) {
               hinzu(aus, hoch, start);
            } else if (passierbar(eben)) {
               boolean gefallen = false;

               for (int dy = 1; dy <= 3; dy++) {
                  BlockPos land = new BlockPos(nx, p.getY() - dy, nz);
                  if (standbar(land)) {
                     hinzu(aus, land, start);
                     gefallen = true;
                     break;
                  }

                  if (fest(land)) {
                     break;
                  }
               }

               if (!gefallen) {
                  BlockPos weit = new BlockPos(p.getX() + 2 * r[0], p.getY(), p.getZ() + 2 * r[1]);
                  if (passierbar(eben.above()) && !fest(eben.below()) && standbar(weit)) {
                     hinzu(aus, weit, start);
                  }
               }
            }
         }
      }

      return aus;
   }

   private static void hinzu(List<Long> aus, BlockPos pos, BlockPos start) {
      if (Math.abs(pos.getX() - start.getX()) <= 64 && Math.abs(pos.getZ() - start.getZ()) <= 64 && Math.abs(pos.getY() - start.getY()) <= 48) {
         aus.add(pos.asLong());
      }
   }

   private static boolean standbar(BlockPos fuss) {
      return fest(fuss.below()) && passierbar(fuss) && passierbar(fuss.above()) && !fluessig(fuss) && !fluessig(fuss.below());
   }

   private static boolean passierbar(BlockPos pos) {
      return mc().level.getBlockState(pos).getCollisionShape(mc().level, pos).isEmpty();
   }

   private static boolean fest(BlockPos pos) {
      return !mc().level.getBlockState(pos).getCollisionShape(mc().level, pos).isEmpty();
   }

   private static boolean fluessig(BlockPos pos) {
      return !mc().level.getBlockState(pos).getFluidState().isEmpty();
   }

   private static BlockPos standflaecheNahe(BlockPos ziel) {
      if (standbar(ziel)) {
         return ziel;
      } else {
         BlockPos oben = ziel.above();
         if (standbar(oben)) {
            return oben;
         } else {
            for (int[] r : RICHTUNGEN) {
               BlockPos n = new BlockPos(ziel.getX() + r[0], ziel.getY(), ziel.getZ() + r[1]);
               if (standbar(n)) {
                  return n;
               }
            }

            return oben;
         }
      }
   }

   private record Knoten(long pos, double g, double f) {
   }
}
