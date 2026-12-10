package net.glowcube.client.bauplan;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

public final class Nbt {
   private Nbt() {
   }

   public static Map<String, Object> lesen(InputStream roh) throws IOException {
      BufferedInputStream gepuffert = new BufferedInputStream(roh);
      gepuffert.mark(2);
      int a = gepuffert.read();
      int b = gepuffert.read();
      gepuffert.reset();
      InputStream quelle = (InputStream)(a == 31 && b == 139 ? new GZIPInputStream(gepuffert) : gepuffert);
      DataInputStream in = new DataInputStream(quelle);
      int typ = in.readUnsignedByte();
      if (typ != 10) {
         throw new IOException("Kein NBT-Compound an der Wurzel");
      } else {
         in.readUTF();
         return (Map<String, Object>)wert(in, 10, 0);
      }
   }

   private static Object wert(DataInputStream in, int typ, int tiefe) throws IOException {
      if (tiefe > 512) {
         throw new IOException("NBT zu tief verschachtelt");
      } else {
         switch (typ) {
            case 1:
               return in.readByte();
            case 2:
               return in.readShort();
            case 3:
               return in.readInt();
            case 4:
               return in.readLong();
            case 5:
               return in.readFloat();
            case 6:
               return in.readDouble();
            case 7: {
               byte[] b = new byte[in.readInt()];
               in.readFully(b);
               return b;
            }
            case 8: {
               int laenge = in.readUnsignedShort();
               byte[] b = new byte[laenge];
               in.readFully(b);
               return new String(b, StandardCharsets.UTF_8);
            }
            case 9:
               int elementTyp = in.readUnsignedByte();
               int anzahl = in.readInt();
               List<Object> liste = new ArrayList<>(Math.max(0, Math.min(anzahl, 65536)));

               for (int i = 0; i < anzahl; i++) {
                  liste.add(wert(in, elementTyp, tiefe + 1));
               }

               return liste;
            case 10:
               Map<String, Object> map = new LinkedHashMap<>();

               while (true) {
                  int t = in.readUnsignedByte();
                  if (t == 0) {
                     return map;
                  }

                  String name = in.readUTF();
                  map.put(name, wert(in, t, tiefe + 1));
               }
            case 11: {
               int[] a = new int[in.readInt()];

               for (int i = 0; i < a.length; i++) {
                  a[i] = in.readInt();
               }

               return a;
            }
            case 12: {
               long[] a = new long[in.readInt()];

               for (int i = 0; i < a.length; i++) {
                  a[i] = in.readLong();
               }

               return a;
            }
            default:
               throw new IOException("Unbekannter NBT-Typ " + typ);
         }
      }
   }
}
