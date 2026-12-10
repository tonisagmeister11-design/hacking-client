package net.glowcube.client.bauplan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Kanone {
   public static final String NAME = "Orbital-Strike-Cannon";
   public static final int HEBEL_X = 33;
   public static final int HEBEL_Y = 52;
   public static final int HEBEL_Z = 3;
   private static final double MINDESTENS = 0.7;
   private final List<int[]> probeStellen = new ArrayList<>();
   private final List<String> probeIds = new ArrayList<>();
   public final List<int[]> leitung = new ArrayList<>();
   public final List<int[]> ladung = new ArrayList<>();
   public final List<int[]> portale = new ArrayList<>();
   public final int[] kern;
   public final int[] muendung;

   private Kanone(Bauplan plan) {
      List<Bauplan.Block> alle = new ArrayList<>();
      int oben = 0;

      for (Bauplan.Block b : plan.bloecke) {
         String id = id(b.zustand());
         if (!id.equals("minecraft:lever") && !id.equals("minecraft:lodestone") && !id.equals("minecraft:air")) {
            alle.add(b);
            oben = Math.max(oben, b.y());
            int[] rel = new int[]{b.x() - 33, b.y() - 52, b.z() - 3};
            switch (id) {
               case "minecraft:redstone_wire":
               case "minecraft:repeater":
               case "minecraft:comparator":
                  this.leitung.add(rel);
                  break;
               case "minecraft:tnt":
                  this.ladung.add(rel);
                  break;
               case "minecraft:nether_portal":
                  this.portale.add(rel);
            }
         }
      }

      int schritt = Math.max(1, alle.size() / 300);

      for (int i = 0; i < alle.size(); i += schritt) {
         Bauplan.Block bx = alle.get(i);
         this.probeStellen.add(new int[]{bx.x() - 33, bx.y() - 52, bx.z() - 3});
         this.probeIds.add(id(bx.zustand()));
      }

      long sx = 0L;
      long sy = 0L;
      long sz = 0L;

      for (int[] t : this.ladung) {
         sx += t[0];
         sy += t[1];
         sz += t[2];
      }

      int n = Math.max(1, this.ladung.size());
      this.kern = new int[]{(int)Math.round((double)sx / n), (int)Math.round((double)sy / n), (int)Math.round((double)sz / n)};
      this.muendung = new int[]{this.kern[0], oben + 1 - 52, this.kern[2]};
      this.leitung.sort(Comparator.comparingDouble(Kanone::laenge));
      this.ladung.sort(Comparator.<int[]>comparingDouble(tx -> abstand(tx, this.kern)).reversed());
   }

   public static Kanone aus(Bauplan plan) {
      return plan == null ? null : new Kanone(plan);
   }

   public int erkennen(int hx, int hy, int hz, Kanone.Welt welt) {
      int beste = -1;
      int besteTreffer = 0;

      for (int drehung = 0; drehung < 4; drehung++) {
         int treffer = 0;

         for (int i = 0; i < this.probeStellen.size(); i++) {
            int[] w = drehen(this.probeStellen.get(i), drehung);
            if (gleich(this.probeIds.get(i), welt.block(hx + w[0], hy + w[1], hz + w[2]))) {
               treffer++;
            }
         }

         if (treffer > besteTreffer) {
            besteTreffer = treffer;
            beste = drehung;
         }
      }

      return besteTreffer >= this.probeStellen.size() * 0.7 ? beste : -1;
   }

   public static int[] drehen(int[] rel, int drehung) {
      return switch (drehung & 3) {
         case 1 -> new int[]{-rel[2], rel[1], rel[0]};
         case 2 -> new int[]{-rel[0], rel[1], -rel[2]};
         case 3 -> new int[]{rel[2], rel[1], -rel[0]};
         default -> rel;
      };
   }

   private static boolean gleich(String plan, String welt) {
      return plan.equals(welt) ? true : istKolben(plan) && istKolben(welt);
   }

   private static boolean istKolben(String id) {
      return id.equals("minecraft:piston")
         || id.equals("minecraft:sticky_piston")
         || id.equals("minecraft:piston_head")
         || id.equals("minecraft:moving_piston")
         || id.equals("minecraft:air");
   }

   private static String id(String zustand) {
      int klammer = zustand.indexOf(91);
      String id = klammer < 0 ? zustand : zustand.substring(0, klammer);
      return id.contains(":") ? id : "minecraft:" + id;
   }

   private static double laenge(int[] t) {
      return Math.sqrt((double)t[0] * t[0] + (double)t[1] * t[1] + (double)t[2] * t[2]);
   }

   private static double abstand(int[] a, int[] b) {
      double dx = a[0] - b[0];
      double dy = a[1] - b[1];
      double dz = a[2] - b[2];
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   public interface Welt {
      String block(int var1, int var2, int var3);
   }
}
