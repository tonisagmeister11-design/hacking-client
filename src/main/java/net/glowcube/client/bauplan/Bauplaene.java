package net.glowcube.client.bauplan;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.glowcube.client.GlowCubeClient;

public final class Bauplaene {
   private static final String INDEX = "/assets/glowcube/schematics/index.txt";
   private static final String[] ENDUNGEN = new String[]{".schem", ".litematic", ".nbt"};

   private Bauplaene() {
   }

   public static Path ordner() {
      return FabricLoader.getInstance().getConfigDir().resolve("glowcube").resolve("schematics");
   }

   private static Map<String, String> eingebaut() {
      Map<String, String> liste = new LinkedHashMap<>();

      try {
         label67: {
            Object var7;
            try (InputStream in = Bauplaene.class.getResourceAsStream("/assets/glowcube/schematics/index.txt")) {
               if (in != null) {
                  BufferedReader leser = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));

                  String zeile;
                  while ((zeile = leser.readLine()) != null) {
                     zeile = zeile.trim();
                     if (!zeile.isEmpty() && !zeile.startsWith("#")) {
                        liste.put(ohneEndung(zeile), zeile);
                     }
                  }
                  break label67;
               }

               var7 = liste;
            }

            return (Map<String, String>)var7;
         }
      } catch (IOException var6) {
         GlowCubeClient.LOGGER.warn("GlowCube: Schematic-Liste nicht lesbar", var6);
      }

      return liste;
   }

   private static Map<String, Path> imOrdner() {
      Map<String, Path> liste = new LinkedHashMap<>();
      Path o = ordner();

      try {
         Files.createDirectories(o);

         try (Stream<Path> dateien = Files.list(o)) {
            dateien.sorted().forEach(p -> {
               String n = p.getFileName().toString();
               if (hatEndung(n)) {
                  liste.put(ohneEndung(n), p);
               }
            });
         }
      } catch (IOException var7) {
         GlowCubeClient.LOGGER.warn("GlowCube: Schematic-Ordner nicht lesbar", var7);
      }

      return liste;
   }

   public static List<String> namen() {
      List<String> namen = new ArrayList<>(eingebaut().keySet());

      for (String n : imOrdner().keySet()) {
         if (!namen.contains(n)) {
            namen.add(n);
         }
      }

      if (namen.isEmpty()) {
         namen.add("(keine Schematics)");
      }

      return namen;
   }

   public static Bauplan laden(String name) {
      Bauplan plan = ladenRoh(name);
      if (plan != null && name.equals("Orbital-Strike-Cannon")) {
         plan.bloecke.add(new Bauplan.Block(33, 51, 3, "minecraft:lodestone"));
         plan.bloecke.add(new Bauplan.Block(33, 52, 3, "minecraft:lever[face=floor,facing=north,powered=false]"));
      }

      return plan;
   }

   private static Bauplan ladenRoh(String name) {
      Path datei = imOrdner().get(name);

      try {
         if (datei != null) {
            Bauplan var12;
            try (InputStream in = Files.newInputStream(datei)) {
               var12 = Bauplan.laden(name, datei.getFileName().toString(), in);
            }

            return var12;
         }

         String eingebauteDatei = eingebaut().get(name);
         if (eingebauteDatei != null) {
            try (InputStream in = Bauplaene.class.getResourceAsStream("/assets/glowcube/schematics/" + eingebauteDatei)) {
               if (in != null) {
                  return Bauplan.laden(name, eingebauteDatei, in);
               }

               return null;
            }
         }
      } catch (RuntimeException | IOException var10) {
         GlowCubeClient.LOGGER.warn("GlowCube: Schematic {} nicht lesbar", name, var10);
      }

      return null;
   }

   private static boolean hatEndung(String n) {
      String k = n.toLowerCase(Locale.ROOT);

      for (String e : ENDUNGEN) {
         if (k.endsWith(e)) {
            return true;
         }
      }

      return false;
   }

   private static String ohneEndung(String n) {
      int punkt = n.lastIndexOf(46);
      return punkt > 0 ? n.substring(0, punkt) : n;
   }
}
