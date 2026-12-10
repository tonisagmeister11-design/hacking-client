package net.glowcube.client.extras;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Kleines Hilfsprogramm ohne Minecraft-Abhaengigkeiten. Laeuft als eigener Prozess:
 * wartet bis das alte Spiel beendet ist (Windows sperrt geladene Jars),
 * benennt dann optional eine Datei um und startet optional das Spiel neu.
 *
 * Aufruf: Neustarter &lt;pid&gt; &lt;von|-&gt; &lt;nach|-&gt; &lt;arbeitsordner&gt; [befehl ...]
 */
public final class Neustarter {
   private Neustarter() {
   }

   public static void main(String[] args) throws Exception {
      long pid = Long.parseLong(args[0]);
      String von = args[1];
      String nach = args[2];
      File ordner = new File(args[3]);
      List<String> befehl = new ArrayList<>(Arrays.asList(args).subList(4, args.length));

      ProcessHandle.of(pid).ifPresent(p -> {
         try {
            p.onExit().get();
         } catch (Exception ignored) {
         }
      });
      Thread.sleep(1500L);

      if (!"-".equals(von) && !"-".equals(nach)) {
         for (int versuch = 0; versuch < 20; versuch++) {
            try {
               Files.move(Path.of(von), Path.of(nach), StandardCopyOption.REPLACE_EXISTING);
               break;
            } catch (Exception e) {
               Thread.sleep(500L);
            }
         }
      }

      if (!befehl.isEmpty()) {
         new ProcessBuilder(befehl).directory(ordner).inheritIO().start();
      }
   }
}
