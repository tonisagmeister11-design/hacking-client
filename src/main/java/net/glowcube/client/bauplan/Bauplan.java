package net.glowcube.client.bauplan;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.Map.Entry;

public final class Bauplan {
   public final String name;
   public final int breite;
   public final int hoehe;
   public final int laenge;
   public final List<Bauplan.Block> bloecke;
   public final List<Bauplan.Daten> daten;
   private static final Set<String> LAGE = Set.of("x", "y", "z", "id", "Id", "Pos", "keepPacked");

   private Bauplan(String name, int breite, int hoehe, int laenge, List<Bauplan.Block> bloecke, List<Bauplan.Daten> daten) {
      this.name = name;
      this.breite = breite;
      this.hoehe = hoehe;
      this.laenge = laenge;
      this.bloecke = bloecke;
      this.daten = daten;
   }

   public int festeBloecke() {
      int n = 0;

      for (Bauplan.Block b : this.bloecke) {
         if (!istLuft(b.zustand)) {
            n++;
         }
      }

      return n;
   }

   public static boolean istLuft(String zustand) {
      return zustand.equals("minecraft:air") || zustand.equals("minecraft:cave_air") || zustand.equals("minecraft:void_air") || zustand.equals("air");
   }

   public static Bauplan laden(String name, String dateiname, InputStream in) throws IOException {
      Map<String, Object> wurzel = Nbt.lesen(in);
      String klein = dateiname.toLowerCase(Locale.ROOT);
      if (klein.endsWith(".litematic")) {
         return litematic(name, wurzel);
      } else {
         return klein.endsWith(".nbt") ? struktur(name, wurzel) : sponge(name, wurzel);
      }
   }

   private static Bauplan sponge(String name, Map<String, Object> wurzel) throws IOException {
      Map<String, Object> s = wurzel.containsKey("Schematic") ? (Map)wurzel.get("Schematic") : wurzel;
      int w = zahl(s.get("Width"));
      int h = zahl(s.get("Height"));
      int l = zahl(s.get("Length"));
      Map<String, Object> palette;
      byte[] daten;
      if (s.containsKey("Blocks")) {
         Map<String, Object> blocks = (Map<String, Object>)s.get("Blocks");
         palette = (Map<String, Object>)blocks.get("Palette");
         daten = (byte[])blocks.get("Data");
      } else {
         palette = (Map<String, Object>)s.get("Palette");
         daten = (byte[])s.get("BlockData");
      }

      if (palette != null && daten != null) {
         String[] nachId = new String[palette.size() + 1];

         for (Entry<String, Object> e : palette.entrySet()) {
            int id = zahl(e.getValue());
            if (id >= nachId.length) {
               nachId = Arrays.copyOf(nachId, id + 1);
            }

            nachId[id] = e.getKey();
         }

         List<Bauplan.Block> liste = new ArrayList<>();
         int stelle = 0;
         int index = 0;

         while (stelle < daten.length && index < w * h * l) {
            int wert = 0;
            int verschiebung = 0;

            while (true) {
               byte b = daten[stelle++];
               wert |= (b & 127) << verschiebung;
               if ((b & 128) == 0) {
                  b = (byte)(index / (w * l));
                  int rest = index % (w * l);
                  int z = rest / w;
                  int x = rest % w;
                  String zustand = wert < nachId.length ? nachId[wert] : null;
                  if (zustand != null && !zustand.startsWith("minecraft:structure_void")) {
                     liste.add(new Bauplan.Block(x, b, z, zustand));
                  }

                  index++;
                  break;
               }

               verschiebung += 7;
            }
         }

         List<Bauplan.Daten> inhalte = new ArrayList<>();
         Object be = s.containsKey("Blocks") ? ((Map)s.get("Blocks")).get("BlockEntities") : s.get("BlockEntities");
         if (be instanceof List) {
            for (Object o : (List)be) {
               Map<String, Object> e = (Map<String, Object>)o;
               int[] pos = (int[])e.get("Pos");
               Map<String, Object> felder = (Map<String, Object>)(e.get("Data") instanceof Map<?, ?> d ? d : e);
               String text = datenText(felder);
               if (pos != null && pos.length == 3 && text != null) {
                  inhalte.add(new Bauplan.Daten(pos[0], pos[1], pos[2], text));
               }
            }
         }

         return new Bauplan(name, w, h, l, liste, inhalte);
      } else {
         throw new IOException("Schematic ohne Palette oder Blockdaten");
      }
   }

   private static Bauplan struktur(String name, Map<String, Object> wurzel) throws IOException {
      List<Object> groesse = (List<Object>)wurzel.get("size");
      List<Object> palette = (List<Object>)wurzel.get("palette");
      if (palette == null && wurzel.get("palettes") instanceof List<?> mehrere && !mehrere.isEmpty()) {
         palette = (List<Object>)mehrere.get(0);
      }

      List<Object> bloecke = (List<Object>)wurzel.get("blocks");
      if (groesse != null && palette != null && bloecke != null) {
         String[] zustaende = new String[palette.size()];

         for (int i = 0; i < zustaende.length; i++) {
            zustaende[i] = zustandText((Map<String, Object>)palette.get(i));
         }

         List<Bauplan.Block> liste = new ArrayList<>();
         List<Bauplan.Daten> daten = new ArrayList<>();

         for (Object o : bloecke) {
            Map<String, Object> b = (Map<String, Object>)o;
            List<Object> pos = (List<Object>)b.get("pos");
            int st = zahl(b.get("state"));
            if (st >= 0 && st < zustaende.length && !zustaende[st].startsWith("minecraft:structure_void")) {
               int x = zahl(pos.get(0));
               int y = zahl(pos.get(1));
               int z = zahl(pos.get(2));
               liste.add(new Bauplan.Block(x, y, z, zustaende[st]));
               if (b.get("nbt") instanceof Map<?, ?> nbt) {
                  String text = datenText((Map<String, Object>)nbt);
                  if (text != null) {
                     daten.add(new Bauplan.Daten(x, y, z, text));
                  }
               }
            }
         }

         return new Bauplan(name, zahl(groesse.get(0)), zahl(groesse.get(1)), zahl(groesse.get(2)), liste, daten);
      } else {
         throw new IOException("Strukturdatei unvollstaendig");
      }
   }

   private static Bauplan litematic(String name, Map<String, Object> wurzel) throws IOException {
      Map<String, Object> regionen = (Map<String, Object>)wurzel.get("Regions");
      if (regionen != null && !regionen.isEmpty()) {
         List<Bauplan.Block> roh = new ArrayList<>();
         List<Bauplan.Daten> rohDaten = new ArrayList<>();
         int minX = Integer.MAX_VALUE;
         int minY = Integer.MAX_VALUE;
         int minZ = Integer.MAX_VALUE;
         int maxX = Integer.MIN_VALUE;
         int maxY = Integer.MIN_VALUE;
         int maxZ = Integer.MIN_VALUE;

         for (Object o : regionen.values()) {
            Map<String, Object> r = (Map<String, Object>)o;
            Map<String, Object> pos = (Map<String, Object>)r.get("Position");
            Map<String, Object> gr = (Map<String, Object>)r.get("Size");
            int px = zahl(pos.get("x"));
            int py = zahl(pos.get("y"));
            int pz = zahl(pos.get("z"));
            int sx = zahl(gr.get("x"));
            int sy = zahl(gr.get("y"));
            int sz = zahl(gr.get("z"));
            int ox = sx < 0 ? px + sx + 1 : px;
            int oy = sy < 0 ? py + sy + 1 : py;
            int oz = sz < 0 ? pz + sz + 1 : pz;
            int ax = Math.abs(sx);
            int ay = Math.abs(sy);
            int az = Math.abs(sz);
            List<Object> pal = (List<Object>)r.get("BlockStatePalette");
            long[] gepackt = (long[])r.get("BlockStates");
            String[] zustaende = new String[pal.size()];

            for (int i = 0; i < zustaende.length; i++) {
               zustaende[i] = zustandText((Map<String, Object>)pal.get(i));
            }

            int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(zustaende.length - 1));
            long maske = (1L << bits) - 1L;
            long gesamt = (long)ax * ay * az;

            for (long i = 0L; i < gesamt; i++) {
               long bitStart = i * bits;
               int feld = (int)(bitStart >>> 6);
               int versatz = (int)(bitStart & 63L);
               long wert = gepackt[feld] >>> versatz;
               if (versatz + bits > 64 && feld + 1 < gepackt.length) {
                  wert |= gepackt[feld + 1] << 64 - versatz;
               }

               int id = (int)(wert & maske);
               String zustand = id < zustaende.length ? zustaende[id] : "minecraft:air";
               if (!zustand.startsWith("minecraft:structure_void")) {
                  int x = (int)(i % ax);
                  int z = (int)(i / ax % az);
                  int y = (int)(i / ((long)ax * az));
                  int wx = ox + x;
                  int wy = oy + y;
                  int wz = oz + z;
                  minX = Math.min(minX, wx);
                  minY = Math.min(minY, wy);
                  minZ = Math.min(minZ, wz);
                  maxX = Math.max(maxX, wx);
                  maxY = Math.max(maxY, wy);
                  maxZ = Math.max(maxZ, wz);
                  roh.add(new Bauplan.Block(wx, wy, wz, zustand));
               }
            }

            Object var37 = r.get("TileEntities");
            if (var37 instanceof List) {
               for (Object k : (List)var37) {
                  Map<String, Object> t = (Map<String, Object>)k;
                  String text = datenText(t);
                  if (text != null && t.get("x") instanceof Number tx && t.get("y") instanceof Number ty && t.get("z") instanceof Number tz) {
                     rohDaten.add(new Bauplan.Daten(ox + tx.intValue(), oy + ty.intValue(), oz + tz.intValue(), text));
                  }
               }
            }
         }

         List<Bauplan.Block> liste = new ArrayList<>(roh.size());

         for (Bauplan.Block b : roh) {
            liste.add(new Bauplan.Block(b.x - minX, b.y - minY, b.z - minZ, b.zustand));
         }

         List<Bauplan.Daten> daten = new ArrayList<>(rohDaten.size());

         for (Bauplan.Daten d : rohDaten) {
            daten.add(new Bauplan.Daten(d.x - minX, d.y - minY, d.z - minZ, d.snbt));
         }

         return new Bauplan(name, maxX - minX + 1, maxY - minY + 1, maxZ - minZ + 1, liste, daten);
      } else {
         throw new IOException("Litematic ohne Regionen");
      }
   }

   private static String datenText(Map<String, Object> felder) {
      Map<String, Object> rest = new LinkedHashMap<>();

      for (Entry<String, Object> e : felder.entrySet()) {
         if (!LAGE.contains(e.getKey())) {
            rest.put(e.getKey(), e.getValue());
         }
      }

      if (rest.isEmpty()) {
         return null;
      } else {
         StringBuilder sb = new StringBuilder();
         snbt(rest, sb);
         return sb.toString();
      }
   }

   public static void snbt(Object wert, StringBuilder sb) {
      if (wert instanceof Map<?, ?> map) {
         sb.append('{');
         boolean erstes = true;

         for (Entry<?, ?> e : map.entrySet()) {
            if (!erstes) {
               sb.append(',');
            }

            zitat((String)e.getKey(), sb);
            sb.append(':');
            snbt(e.getValue(), sb);
            erstes = false;
         }

         sb.append('}');
      } else if (wert instanceof List<?> liste) {
         sb.append('[');

         for (int i = 0; i < liste.size(); i++) {
            if (i > 0) {
               sb.append(',');
            }

            snbt(liste.get(i), sb);
         }

         sb.append(']');
      } else if (wert instanceof String text) {
         zitat(text, sb);
      } else if (wert instanceof Byte b) {
         sb.append(b).append('b');
      } else if (wert instanceof Short sh) {
         sb.append(sh).append('s');
      } else if (wert instanceof Long l) {
         sb.append(l).append('L');
      } else if (wert instanceof Float f) {
         sb.append(f).append('f');
      } else if (wert instanceof Double d) {
         sb.append(d).append('d');
      } else if (wert instanceof byte[] feld) {
         sb.append("[B;");

         for (int i = 0; i < feld.length; i++) {
            sb.append(i > 0 ? "," : "").append(feld[i]).append('b');
         }

         sb.append(']');
      } else if (wert instanceof int[] feld) {
         sb.append("[I;");

         for (int i = 0; i < feld.length; i++) {
            sb.append(i > 0 ? "," : "").append(feld[i]);
         }

         sb.append(']');
      } else if (wert instanceof long[] feld) {
         sb.append("[L;");

         for (int i = 0; i < feld.length; i++) {
            sb.append(i > 0 ? "," : "").append(feld[i]).append('L');
         }

         sb.append(']');
      } else {
         sb.append(wert);
      }
   }

   private static void zitat(String text, StringBuilder sb) {
      sb.append('"');

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         if (c == '"' || c == '\\') {
            sb.append('\\');
         }

         sb.append(c);
      }

      sb.append('"');
   }

   private static String zustandText(Map<String, Object> eintrag) {
      String name = (String)eintrag.get("Name");
      if (eintrag.get("Properties") instanceof Map<?, ?> p && !p.isEmpty()) {
         StringBuilder sb = new StringBuilder(name).append('[');
         boolean erstes = true;

         for (Entry<?, ?> e : new TreeMap<>(p).entrySet()) {
            if (!erstes) {
               sb.append(',');
            }

            sb.append(e.getKey()).append('=').append(e.getValue());
            erstes = false;
         }

         return sb.append(']').toString();
      } else {
         return name;
      }
   }

   private static int zahl(Object o) {
      if (o instanceof Number n) {
         return n.intValue();
      } else {
         throw new IllegalArgumentException("Keine Zahl: " + o);
      }
   }

   public record Block(int x, int y, int z, String zustand) {
   }

   public record Daten(int x, int y, int z, String snbt) {
   }
}
