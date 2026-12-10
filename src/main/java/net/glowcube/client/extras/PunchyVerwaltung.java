package net.glowcube.client.extras;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.lang.management.ManagementFactory;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.DoubleConsumer;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.glowcube.client.GlowCubeClient;

/**
 * Punchy (First-Person-Animationen, modrinth.com/mod/punchy-fpa) per Knopfdruck.
 * Punchy ist "All Rights Reserved" und darf nicht in GlowCube eingebaut werden -
 * deshalb wird die offizielle Datei von Modrinth geladen (Pruefsumme wird kontrolliert)
 * und in den mods-Ordner gelegt. Mod-Code laesst sich nicht zur Laufzeit laden,
 * darum ist danach ein Neustart noetig.
 */
public final class PunchyVerwaltung {
   public static final String MOD_ID = "punchy";
   private static final String PROJEKT = "punchy-fpa";
   private static final String AUS = ".glowcube-aus";
   private static final Set<String> BEKANNTE_STARTKLASSEN = Set.of(
      "net.fabricmc.loader.impl.launch.knot.KnotClient",
      "net.fabricmc.loader.launch.knot.KnotClient",
      "net.fabricmc.devlaunchinjector.Main"
   );

   /** Was nach dem naechsten Neustart gelten soll (null = nichts geplant). */
   private static Boolean geplant;
   /** Datei, die beim Beenden umbenannt werden muss (Windows sperrt geladene Jars). */
   private static Path beimBeendenVon;
   private static Path beimBeendenNach;

   private PunchyVerwaltung() {
   }

   public static boolean geladen() {
      return FabricLoader.getInstance().isModLoaded(MOD_ID);
   }

   /** Soll Punchy (nach einem eventuell noetigen Neustart) aktiv sein? */
   public static boolean sollAktiv() {
      return geplant != null ? geplant : geladen();
   }

   public static boolean neustartNoetig() {
      return geplant != null && geplant != geladen();
   }

   private static Path modsOrdner() {
      return FabricLoader.getInstance().getGameDir().resolve("mods");
   }

   private static Optional<Path> geladeneDatei() {
      return FabricLoader.getInstance().getModContainer(MOD_ID)
         .map(ModContainer::getOrigin)
         .flatMap(o -> {
            try {
               return o.getPaths().stream().filter(p -> p.toString().endsWith(".jar")).findFirst();
            } catch (UnsupportedOperationException e) {
               return Optional.empty();
            }
         });
   }

   private static List<Path> abgeschalteteDateien() {
      List<Path> liste = new ArrayList<>();
      try (Stream<Path> s = Files.list(modsOrdner())) {
         s.filter(p -> {
            String n = p.getFileName().toString().toLowerCase();
            return n.startsWith("punchy") && n.endsWith(".jar" + AUS);
         }).forEach(liste::add);
      } catch (Exception ignored) {
      }
      return liste;
   }

   /** Ausschalten: die Jar wird beim Beenden in "*.jar.glowcube-aus" umbenannt. */
   public static void ausschalten() {
      Optional<Path> datei = geladeneDatei();
      if (datei.isPresent()) {
         beimBeendenVon = datei.get();
         beimBeendenNach = datei.get().resolveSibling(datei.get().getFileName() + AUS);
         geplant = false;
      } else {
         geplant = null;
      }
   }

   /**
    * Einschalten: eine frueher abgeschaltete Datei wird wieder aktiviert,
    * sonst die passende Version von Modrinth geladen. Blockiert - nicht im Render-Thread aufrufen.
    */
   public static String einschalten(DoubleConsumer fortschritt) throws Exception {
      if (geladen()) {
         beimBeendenVon = null;
         beimBeendenNach = null;
         geplant = null;
         return "Punchy ist bereits aktiv.";
      }

      List<Path> alt = abgeschalteteDateien();
      if (!alt.isEmpty()) {
         Path p = alt.get(0);
         String name = p.getFileName().toString();
         Files.move(p, p.resolveSibling(name.substring(0, name.length() - AUS.length())), StandardCopyOption.REPLACE_EXISTING);
         geplant = true;
         fortschritt.accept(1.0);
         return "Punchy wurde wieder eingeschaltet.";
      }

      String mc = FabricLoader.getInstance().getModContainer("minecraft")
         .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElseThrow();
      HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NORMAL).build();
      String url = "https://api.modrinth.com/v2/project/" + PROJEKT + "/version?loaders="
         + URLEncoder.encode("[\"fabric\"]", StandardCharsets.UTF_8)
         + "&game_versions=" + URLEncoder.encode("[\"" + mc + "\"]", StandardCharsets.UTF_8);
      HttpResponse<String> antwort = http.send(anfrage(url), HttpResponse.BodyHandlers.ofString());
      if (antwort.statusCode() != 200) {
         throw new IllegalStateException("Modrinth antwortet mit Status " + antwort.statusCode());
      }
      JsonArray versionen = JsonParser.parseString(antwort.body()).getAsJsonArray();
      if (versionen.isEmpty()) {
         throw new IllegalStateException("Es gibt (noch) kein Punchy fuer Minecraft " + mc + ".");
      }
      JsonObject version = versionen.get(0).getAsJsonObject();
      JsonObject datei = null;
      for (JsonElement e : version.getAsJsonArray("files")) {
         JsonObject f = e.getAsJsonObject();
         if (datei == null || f.get("primary").getAsBoolean()) {
            datei = f;
         }
      }
      if (datei == null) {
         throw new IllegalStateException("Modrinth liefert keine Datei.");
      }
      String dateiname = datei.get("filename").getAsString();
      if (!dateiname.matches("[A-Za-z0-9._+-]+\\.jar")) {
         throw new IllegalStateException("Unerwarteter Dateiname: " + dateiname);
      }
      String sha512 = datei.getAsJsonObject("hashes").get("sha512").getAsString();
      long groesse = datei.get("size").getAsLong();

      Files.createDirectories(modsOrdner());
      Path ziel = modsOrdner().resolve(dateiname);
      Path teil = modsOrdner().resolve(dateiname + ".part");
      HttpResponse<java.io.InputStream> download = http.send(anfrage(datei.get("url").getAsString()), HttpResponse.BodyHandlers.ofInputStream());
      if (download.statusCode() != 200) {
         throw new IllegalStateException("Download fehlgeschlagen (Status " + download.statusCode() + ")");
      }
      MessageDigest pruefer = MessageDigest.getInstance("SHA-512");
      try (java.io.InputStream in = download.body(); java.io.OutputStream out = Files.newOutputStream(teil)) {
         byte[] puffer = new byte[65536];
         long gelesen = 0;
         int n;
         while ((n = in.read(puffer)) > 0) {
            out.write(puffer, 0, n);
            pruefer.update(puffer, 0, n);
            gelesen += n;
            fortschritt.accept(groesse > 0 ? Math.min(1.0, (double)gelesen / groesse) : 0.5);
         }
      }
      if (!HexFormat.of().formatHex(pruefer.digest()).equalsIgnoreCase(sha512)) {
         Files.deleteIfExists(teil);
         throw new IllegalStateException("Pruefsumme stimmt nicht - Datei wurde verworfen.");
      }
      Files.move(teil, ziel, StandardCopyOption.REPLACE_EXISTING);
      geplant = true;
      GlowCubeClient.LOGGER.info("GlowCube: Punchy {} nach {} geladen", version.get("version_number").getAsString(), ziel);
      return "Punchy " + version.get("version_number").getAsString() + " wurde installiert.";
   }

   private static HttpRequest anfrage(String url) {
      return HttpRequest.newBuilder(URI.create(url))
         .timeout(Duration.ofSeconds(60))
         .header("User-Agent", "GlowCube/" + GlowCubeClient.VERSION + " (Minecraft-Client-Mod)")
         .GET().build();
   }

   /**
    * Startet das Hilfsprogramm, das nach dem Beenden aufraeumt und (wenn moeglich) das Spiel neu startet.
    * @return true, wenn ein automatischer Neustart vorbereitet wurde.
    */
   public static boolean beimBeendenVorbereiten(boolean neuStarten) {
      List<String> spiel = neuStarten ? spielBefehl() : List.of();
      boolean mitNeustart = !spiel.isEmpty();
      if (beimBeendenVon == null && !mitNeustart) {
         return false;
      }
      try {
         Path eigenesJar = FabricLoader.getInstance().getModContainer(GlowCubeClient.MOD_ID).orElseThrow().getOrigin().getPaths().get(0);
         List<String> befehl = new ArrayList<>();
         befehl.add(javaProgramm(true));
         befehl.add("-cp");
         befehl.add(eigenesJar.toString());
         befehl.add(Neustarter.class.getName());
         befehl.add(Long.toString(ProcessHandle.current().pid()));
         befehl.add(beimBeendenVon == null ? "-" : beimBeendenVon.toString());
         befehl.add(beimBeendenNach == null ? "-" : beimBeendenNach.toString());
         befehl.add(System.getProperty("user.dir"));
         befehl.addAll(spiel);
         new ProcessBuilder(befehl)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start();
         beimBeendenVon = null;
         return mitNeustart;
      } catch (Exception e) {
         GlowCubeClient.LOGGER.warn("GlowCube: Neustart-Helfer konnte nicht gestartet werden", e);
         return false;
      }
   }

   private static String javaProgramm(boolean ohneKonsole) {
      String befehl = ProcessHandle.current().info().command().orElse(null);
      Path java = befehl != null ? Path.of(befehl) : Path.of(System.getProperty("java.home"), "bin", "java");
      if (ohneKonsole) {
         Path javaw = java.resolveSibling("javaw.exe");
         if (Files.exists(javaw)) {
            return javaw.toString();
         }
      }
      return java.toString();
   }

   /** Baut den Startbefehl des laufenden Spiels nach. Leer, wenn das nicht sicher geht. */
   private static List<String> spielBefehl() {
      try {
         String kommando = System.getProperty("sun.java.command");
         if (kommando == null || kommando.isBlank()) {
            return List.of();
         }
         String[] teile = kommando.trim().split(" ");
         String hauptklasse = teile[0];
         if (!BEKANNTE_STARTKLASSEN.contains(hauptklasse)) {
            // z.B. Prism/MultiMC-Starter: die bekommen ihre Daten ueber stdin - kein Nachbau moeglich.
            return List.of();
         }
         List<String> spielArgs = new ArrayList<>();
         // Minecraft-Argumente sind immer "--schluessel wert"; Leerzeichen in Pfaden wieder zusammenfuegen.
         for (int i = 1; i < teile.length; i++) {
            String t = teile[i];
            if (t.startsWith("--") || spielArgs.isEmpty() || spielArgs.get(spielArgs.size() - 1).startsWith("--")) {
               spielArgs.add(t);
            } else {
               spielArgs.set(spielArgs.size() - 1, spielArgs.get(spielArgs.size() - 1) + " " + t);
            }
         }
         List<String> befehl = new ArrayList<>();
         befehl.add(javaProgramm(false));
         befehl.addAll(ManagementFactory.getRuntimeMXBean().getInputArguments());
         befehl.add("-cp");
         befehl.add(System.getProperty("java.class.path"));
         befehl.add(hauptklasse);
         befehl.addAll(spielArgs);
         return befehl;
      } catch (Exception e) {
         return List.of();
      }
   }

   static String dateiInfo() {
      return geladeneDatei().map(p -> p.getFileName().toString()).orElse("-") + " in " + modsOrdner() + File.separator;
   }
}
