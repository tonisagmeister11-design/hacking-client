package net.glowcube.client.agent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

final class AgentPfad {
   private static final int[][] RICHTUNGEN = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
   private final ServerLevel welt;
   private final boolean bausteine;
   private final boolean graben;
   private final HashMap<Long, Double> zellKosten = new HashMap<>();
   private final HashMap<Long, Boolean> traegtCache = new HashMap<>();

   AgentPfad(ServerLevel welt, boolean bausteine) {
      this(welt, bausteine, true);
   }

   AgentPfad(ServerLevel welt, boolean bausteine, boolean graben) {
      this.welt = welt;
      this.bausteine = bausteine;
      this.graben = graben;
   }

   List<BlockPos> suchen(BlockPos start, Predicate<BlockPos> ziel, BlockPos richtwert, int maxKnoten, int maxAbstand) {
      PriorityQueue<AgentPfad.Knoten> offen = new PriorityQueue<>((a, b) -> Double.compare(a.f, b.f));
      HashMap<Long, Double> besteG = new HashMap<>();
      offen.add(new AgentPfad.Knoten(start, 0.0, schaetzung(start, richtwert), null));
      besteG.put(start.asLong(), 0.0);
      int besucht = 0;

      while (!offen.isEmpty() && besucht < maxKnoten) {
         AgentPfad.Knoten k = offen.poll();
         Double bekannt = besteG.get(k.pos.asLong());
         if (bekannt == null || !(bekannt < k.g)) {
            besucht++;
            if (ziel.test(k.pos)) {
               return weg(k);
            }

            for (AgentPfad.Zug zug : this.zuege(k.pos)) {
               if (zug.kosten != Double.POSITIVE_INFINITY && zug.nach.distManhattan(start) <= maxAbstand) {
                  double g = k.g + zug.kosten;
                  long schluessel = zug.nach.asLong();
                  Double alt = besteG.get(schluessel);
                  if (alt == null || g < alt) {
                     besteG.put(schluessel, g);
                     offen.add(new AgentPfad.Knoten(zug.nach, g, g + schaetzung(zug.nach, richtwert), k));
                  }
               }
            }
         }
      }

      return null;
   }

   private static double schaetzung(BlockPos a, BlockPos b) {
      return a.distManhattan(b);
   }

   private static List<BlockPos> weg(AgentPfad.Knoten k) {
      List<BlockPos> liste = new ArrayList<>();

      for (AgentPfad.Knoten n = k; n.vorher != null; n = n.vorher) {
         liste.add(n.pos);
      }

      Collections.reverse(liste);
      return liste;
   }

   private List<AgentPfad.Zug> zuege(BlockPos p) {
      List<AgentPfad.Zug> liste = new ArrayList<>(10);

      for (int[] r : RICHTUNGEN) {
         BlockPos seit = p.offset(r[0], 0, r[1]);
         liste.add(new AgentPfad.Zug(seit, 1.0 + this.zelle(seit) + this.zelle(seit.above()) + this.halt(seit)));
         BlockPos hoch = seit.above();
         liste.add(new AgentPfad.Zug(hoch, 1.5 + this.zelle(p.above(2)) + this.zelle(hoch) + this.zelle(hoch.above()) + this.halt(hoch)));
         BlockPos runter = seit.below();
         liste.add(new AgentPfad.Zug(runter, 1.5 + this.zelle(seit.above()) + this.zelle(seit) + this.zelle(runter) + this.halt(runter)));
      }

      BlockPos unten = p.below();
      liste.add(new AgentPfad.Zug(unten, 2.0 + this.zelle(unten) + this.halt(unten)));
      if (this.bausteine) {
         BlockPos oben = p.above();
         liste.add(new AgentPfad.Zug(oben, 4.0 + this.zelle(oben.above())));
      }

      return liste;
   }

   double zelle(BlockPos p) {
      long schluessel = p.asLong();
      Double c = this.zellKosten.get(schluessel);
      if (c != null) {
         return c;
      } else {
         double kosten;
         if (AgentBloecke.geladen(this.welt, p) && !this.welt.isOutsideBuildHeight(p)) {
            BlockState s = this.welt.getBlockState(p);
            if (AgentBloecke.frei(this.welt, p, s)) {
               kosten = s.getFluidState().isEmpty() ? 0.0 : 2.0;
            } else if (this.graben && AgentBloecke.abbaubar(this.welt, p, s)) {
               kosten = 1.0 + AgentBloecke.abbauTicks(this.welt, p, s) / 4.0;
            } else {
               kosten = Double.POSITIVE_INFINITY;
            }
         } else {
            kosten = Double.POSITIVE_INFINITY;
         }

         this.zellKosten.put(schluessel, kosten);
         return kosten;
      }
   }

   private double halt(BlockPos fuesse) {
      BlockPos unten = fuesse.below();
      long schluessel = unten.asLong();
      Boolean traegt = this.traegtCache.get(schluessel);
      if (traegt == null) {
         traegt = AgentBloecke.geladen(this.welt, unten) && AgentBloecke.traegt(this.welt, unten, this.welt.getBlockState(unten));
         this.traegtCache.put(schluessel, traegt);
      }

      if (traegt) {
         return 0.0;
      } else {
         return this.bausteine ? 3.0 : Double.POSITIVE_INFINITY;
      }
   }

   private record Knoten(BlockPos pos, double g, double f, AgentPfad.Knoten vorher) {
   }

   private record Zug(BlockPos nach, double kosten) {
   }
}
