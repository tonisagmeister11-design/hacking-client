package net.glowcube.client.matrix;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.glowcube.client.GlowCubeClient;

/** Client-Seite des Matrix-Hacks: Verbindung zum Server und alles, was der Server gemeldet hat. */
public final class MatrixClient {
   public enum Status { UNBEKANNT, PRUEFT, ERLAUBT, VERBOTEN }

   public record Spieler(UUID id, String name, String dim, double x, double y, double z, float leben, float maxLeben) {
   }

   public static final class Kachel {
      public final int[] farbe = new int[256];
      public final short[] hoehe = new short[256];
      public boolean vorhanden;
      public boolean veraltet;
   }

   public record Meldung(String text, long zeit) {
   }

   private static Status status = Status.UNBEKANNT;
   private static String grund = "";
   private static boolean eingefroren;
   private static List<Spieler> spieler = new ArrayList<>();
   private static final Map<String, Long2ObjectOpenHashMap<Kachel>> KARTE = new HashMap<>();
   private static final Map<String, Long2LongOpenHashMap> ANGEFRAGT = new HashMap<>();
   private static final List<Meldung> MELDUNGEN = new ArrayList<>();

   private MatrixClient() {
   }

   public static void registrieren() {
      PayloadTypeRegistry.serverboundPlay().register(MatrixPaket.TYP, MatrixPaket.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(MatrixPaket.TYP, MatrixPaket.CODEC);
      ClientPlayNetworking.registerGlobalReceiver(MatrixPaket.TYP, (paket, ctx) -> empfangen(paket.daten()));
      // Server-Seite fuer die eigene Welt (integrierter Server, auch fuer LAN-Gaeste mit GlowCube).
      ServerPlayNetworking.registerGlobalReceiver(MatrixPaket.TYP, (paket, ctx) -> MatrixServer.empfangen(ctx.player(), paket.daten()));
      MatrixServer.registrieren();
   }

   /** Gibt es auf der anderen Seite einen Matrix-Server (eigene Welt mit GlowCube oder AdminField-Plugin)? */
   public static boolean gegenstelle() {
      try {
         return ClientPlayNetworking.canSend(MatrixPaket.TYP);
      } catch (Exception e) {
         return false;
      }
   }

   public static void senden(byte[] daten) {
      if (gegenstelle()) {
         ClientPlayNetworking.send(new MatrixPaket(daten));
      }
   }

   public static void zuruecksetzen() {
      status = Status.UNBEKANNT;
      grund = "";
      eingefroren = false;
      spieler = new ArrayList<>();
      KARTE.clear();
      ANGEFRAGT.clear();
      MELDUNGEN.clear();
   }

   public static void hallo() {
      status = Status.PRUEFT;
      senden(new MatrixProtokoll.Schreiber(MatrixProtokoll.C_HALLO).i(MatrixProtokoll.VERSION).fertig());
   }

   private static void empfangen(byte[] daten) {
      try {
         MatrixProtokoll.Leser in = new MatrixProtokoll.Leser(daten);
         switch (in.typ) {
            case MatrixProtokoll.S_STATUS -> {
               boolean erlaubt = in.bool();
               grund = in.t();
               eingefroren = in.bool();
               status = erlaubt ? Status.ERLAUBT : Status.VERBOTEN;
            }
            case MatrixProtokoll.S_SPIELER -> {
               int n = in.i();
               List<Spieler> neu = new ArrayList<>(n);
               for (int k = 0; k < n; k++) {
                  neu.add(new Spieler(UUID.fromString(in.t()), in.t(), in.t(), in.d(), in.d(), in.d(), in.f(), in.f()));
               }
               spieler = neu;
            }
            case MatrixProtokoll.S_KARTE -> {
               String dim = in.t();
               int n = in.i();
               Long2ObjectOpenHashMap<Kachel> karte = KARTE.computeIfAbsent(dim, d -> new Long2ObjectOpenHashMap<>());
               for (int k = 0; k < n; k++) {
                  int cx = in.i();
                  int cz = in.i();
                  Kachel kachel = new Kachel();
                  kachel.vorhanden = in.bool();
                  if (kachel.vorhanden) {
                     for (int j = 0; j < 256; j++) {
                        kachel.farbe[j] = in.i();
                     }
                     for (int j = 0; j < 256; j++) {
                        kachel.hoehe[j] = in.s();
                     }
                  }
                  karte.put(schluessel(cx, cz), kachel);
               }
            }
            case MatrixProtokoll.S_MELDUNG -> meldung(in.t());
            default -> {
            }
         }
      } catch (Exception e) {
         GlowCubeClient.LOGGER.warn("GlowCube: Matrix-Paket nicht lesbar", e);
      }
   }

   public static void meldung(String text) {
      synchronized (MELDUNGEN) {
         MELDUNGEN.add(new Meldung(text, System.currentTimeMillis()));
         while (MELDUNGEN.size() > 6) {
            MELDUNGEN.remove(0);
         }
      }
   }

   public static List<Meldung> meldungen() {
      synchronized (MELDUNGEN) {
         MELDUNGEN.removeIf(m -> System.currentTimeMillis() - m.zeit() > 6000L);
         return new ArrayList<>(MELDUNGEN);
      }
   }

   public static long schluessel(int cx, int cz) {
      return (long)cx & 0xFFFFFFFFL | (long)cz << 32;
   }

   public static Kachel kachel(String dim, int cx, int cz) {
      Long2ObjectOpenHashMap<Kachel> karte = KARTE.get(dim);
      return karte == null ? null : karte.get(schluessel(cx, cz));
   }

   /** Merkt eine Anfrage vor; gibt true zurueck, wenn sie (erneut) gesendet werden darf. */
   public static boolean anfragenErlaubt(String dim, int cx, int cz) {
      Long2LongOpenHashMap liste = ANGEFRAGT.computeIfAbsent(dim, d -> new Long2LongOpenHashMap());
      long k = schluessel(cx, cz);
      long jetzt = System.currentTimeMillis();
      if (jetzt - liste.getOrDefault(k, 0L) < 4000L) {
         return false;
      }
      liste.put(k, jetzt);
      return true;
   }

   /** Kacheln um einen Punkt verwerfen, damit sie nach einer Aktion neu geladen werden. */
   public static void veraltet(String dim, double x, double z, int radius) {
      Long2ObjectOpenHashMap<Kachel> karte = KARTE.get(dim);
      Long2LongOpenHashMap liste = ANGEFRAGT.get(dim);
      int r = (radius >> 4) + 1;
      int mx = (int)Math.floor(x) >> 4;
      int mz = (int)Math.floor(z) >> 4;
      for (int cx = mx - r; cx <= mx + r; cx++) {
         for (int cz = mz - r; cz <= mz + r; cz++) {
            Kachel k = karte == null ? null : karte.get(schluessel(cx, cz));
            if (k != null) {
               k.veraltet = true;
            }
            if (liste != null) {
               liste.remove(schluessel(cx, cz));
            }
         }
      }
   }

   public static Status status() {
      return status;
   }

   public static String grund() {
      return grund;
   }

   public static boolean eingefroren() {
      return eingefroren;
   }

   public static List<Spieler> spieler() {
      return spieler;
   }
}
