package net.glowcube.client.util;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Stream;
import net.glowcube.client.GlowCubeClient;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.resources.Resource;

public final class PixelPaket {
   private static final String NAME = "GlowCube-Pixel";
   private static final String ID = "file/GlowCube-Pixel";
   private static List<String> vorher;

   private PixelPaket() {
   }

   public static boolean aktiv() {
      return vorher != null;
   }

   public static void an() {
      if (vorher == null) {
         Minecraft mc = Minecraft.getInstance();
         PackRepository paketliste = mc.getResourcePackRepository();
         List<String> ausgangslage = new ArrayList<>(paketliste.getSelectedIds());

         try {
            if (!ausgangslage.contains("file/GlowCube-Pixel")) {
               erzeugen(mc);
            }

            paketliste.reload();
            if (!paketliste.getAvailableIds().contains("file/GlowCube-Pixel")) {
               GlowCubeClient.LOGGER.warn("GlowCube: Pixel-Paket wurde nicht gefunden");
               return;
            }

            List<String> neu = new ArrayList<>(ausgangslage);
            neu.remove("file/GlowCube-Pixel");
            neu.add("file/GlowCube-Pixel");
            vorher = ausgangslage;
            paketliste.setSelected(neu);
            mc.reloadResourcePacks();
         } catch (RuntimeException | IOException var4) {
            GlowCubeClient.LOGGER.warn("GlowCube: Pixel-Paket konnte nicht erzeugt werden", var4);
         }
      }
   }

   public static void aus() {
      if (vorher != null) {
         List<String> zurueck = vorher;
         vorher = null;
         Minecraft mc = Minecraft.getInstance();
         mc.execute(() -> {
            try {
               PackRepository paketliste = mc.getResourcePackRepository();
               paketliste.setSelected(zurueck);
               mc.reloadResourcePacks();
            } catch (RuntimeException var3) {
               GlowCubeClient.LOGGER.warn("GlowCube: Paketliste konnte nicht zurueckgesetzt werden", var3);
            }
         });
      }
   }

   private static void erzeugen(Minecraft mc) throws IOException {
      Path ordner = mc.getResourcePackDirectory().resolve("GlowCube-Pixel");
      loeschen(ordner);
      Files.createDirectories(ordner);
      PackFormat format = SharedConstants.getCurrentVersion().packVersion(PackType.CLIENT_RESOURCES);
      String mcmeta = "{\n  \"pack\": {\n    \"description\": \"GlowCube Performance: jeder Block ein Pixel\",\n    \"min_format\": "
         + format.major()
         + ",\n    \"max_format\": "
         + format.major()
         + "\n  }\n}\n";
      Files.writeString(ordner.resolve("pack.mcmeta"), mcmeta, StandardCharsets.UTF_8);
      Map<Identifier, Resource> texturen = mc.getResourceManager().listResources("textures/block", idx -> idx.getPath().endsWith(".png"));
      int geschrieben = 0;

      for (Entry<Identifier, Resource> eintrag : texturen.entrySet()) {
         Identifier id = eintrag.getKey();

         Integer farbe;
         try (InputStream in = eintrag.getValue().open()) {
            NativeImage bild = NativeImage.read(in);

            try {
               farbe = durchschnitt(bild);
            } catch (Throwable var18) {
               if (bild != null) {
                  try {
                     bild.close();
                  } catch (Throwable var16) {
                     var18.addSuppressed(var16);
                  }
               }

               throw var18;
            }

            if (bild != null) {
               bild.close();
            }
         } catch (RuntimeException | IOException var20) {
            continue;
         }

         if (farbe != null) {
            Path ziel = ordner.resolve("assets").resolve(id.getNamespace()).resolve(id.getPath());
            Files.createDirectories(ziel.getParent());
            NativeImage pixel = new NativeImage(1, 1, false);

            try {
               pixel.setPixel(0, 0, farbe);
               pixel.writeToFile(ziel);
            } catch (Throwable var17) {
               try {
                  pixel.close();
               } catch (Throwable var14) {
                  var17.addSuppressed(var14);
               }

               throw var17;
            }

            pixel.close();
            Identifier var23 = Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath() + ".mcmeta");
            if (mc.getResourceManager().getResource(var23).isPresent()) {
               Files.writeString(ziel.resolveSibling(ziel.getFileName() + ".mcmeta"), "{}\n", StandardCharsets.UTF_8);
            }

            geschrieben++;
         }
      }

      GlowCubeClient.LOGGER.info("GlowCube: Pixel-Paket mit {} Blocktexturen erzeugt", geschrieben);
   }

   private static Integer durchschnitt(NativeImage bild) {
      int breite = bild.getWidth();
      int hoehe = Math.min(bild.getHeight(), breite);
      long r = 0L;
      long g = 0L;
      long b = 0L;
      long deckSumme = 0L;
      int durchsichtig = 0;
      int anzahl = breite * hoehe;
      if (anzahl == 0) {
         return null;
      } else {
         for (int y = 0; y < hoehe; y++) {
            for (int x = 0; x < breite; x++) {
               int argb = bild.getPixel(x, y);
               int a = argb >>> 24 & 0xFF;
               if (a < 16) {
                  durchsichtig++;
               } else {
                  r += (long)(argb >> 16 & 0xFF) * a;
                  g += (long)(argb >> 8 & 0xFF) * a;
                  b += (long)(argb & 0xFF) * a;
                  deckSumme += a;
               }
            }
         }

         if (deckSumme != 0L && durchsichtig * 10 <= anzahl * 4) {
            int alpha = (int)Math.min(255L, deckSumme / anzahl);
            if (alpha > 200 || durchsichtig > 0) {
               alpha = 255;
            }

            return alpha << 24 | (int)(r / deckSumme) << 16 | (int)(g / deckSumme) << 8 | (int)(b / deckSumme);
         } else {
            return null;
         }
      }
   }

   private static void loeschen(Path ordner) throws IOException {
      if (Files.exists(ordner)) {
         try (Stream<Path> alle = Files.walk(ordner)) {
            for (Path p : alle.sorted(Comparator.reverseOrder()).toList()) {
               Files.deleteIfExists(p);
            }
         }
      }
   }
}
