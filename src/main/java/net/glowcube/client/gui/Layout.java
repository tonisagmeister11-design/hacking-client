package net.glowcube.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.glowcube.client.core.Category;

public final class Layout {
   private static final Map<Category, Fenster> FENSTER = new LinkedHashMap<>();

   private Layout() {
   }

   private static void anlegen() {
      if (FENSTER.isEmpty()) {
         for (Category.Bereich bereich : Category.Bereich.values()) {
            int i = 0;

            for (Category kategorie : Category.values()) {
               if (kategorie.bereich() == bereich) {
                  int spalte = i % 4;
                  int zeile = i / 4;
                  FENSTER.put(kategorie, new Fenster(kategorie, 16 + spalte * 162, 44 + zeile * 240));
                  i++;
               }
            }
         }
      }
   }

   public static List<Fenster> alle() {
      anlegen();
      return new ArrayList<>(FENSTER.values());
   }

   public static List<Fenster> imBereich(Category.Bereich bereich) {
      anlegen();
      List<Fenster> result = new ArrayList<>();

      for (Fenster fenster : FENSTER.values()) {
         if (fenster.kategorie.bereich() == bereich) {
            result.add(fenster);
         }
      }

      return result;
   }

   public static Fenster fuer(Category kategorie) {
      anlegen();
      return FENSTER.get(kategorie);
   }

   public static void zuruecksetzen() {
      FENSTER.clear();
      anlegen();
   }

   /**
    * Ragt ein Fenster des Bereichs rechts aus dem Bildschirm (kleiner Bildschirm / grosse GUI-Skalierung),
    * werden die Fenster in so viele Spalten verteilt, wie hineinpassen. Nach unten scrollt man mit dem Mausrad.
    */
   public static void einpassen(Category.Bereich bereich, int breite) {
      List<Fenster> liste = imBereich(bereich);
      boolean passt = true;
      for (Fenster f : liste) {
         if (f.x + 150.0F > breite || f.x < 0.0F) {
            passt = false;
         }
      }
      if (passt) {
         return;
      }
      int spalten = Math.max(1, (breite - 16) / 162);
      float oben = 44.0F;
      for (Fenster f : liste) {
         oben = Math.min(oben, f.y);
      }
      float[] unten = new float[spalten];
      java.util.Arrays.fill(unten, oben);
      for (Fenster f : liste) {
         int s = 0;
         for (int i = 1; i < spalten; i++) {
            if (unten[i] < unten[s]) {
               s = i;
            }
         }
         f.x = 16.0F + s * 162.0F;
         f.y = unten[s];
         unten[s] += hoehe(f) + 10.0F;
      }
   }

   private static float hoehe(Fenster f) {
      if (f.eingeklappt) {
         return 20.0F;
      }
      int n = 0;
      try {
         n = net.glowcube.client.GlowCubeClient.modules().inCategory(f.kategorie).size();
      } catch (RuntimeException e) {
         n = 8;
      }
      return 20.0F + n * 17.0F + 6.0F;
   }

   public static JsonObject speichern() {
      anlegen();
      JsonObject wurzel = new JsonObject();

      for (Fenster fenster : FENSTER.values()) {
         JsonObject eintrag = new JsonObject();
         eintrag.addProperty("x", fenster.x);
         eintrag.addProperty("y", fenster.y);
         eintrag.addProperty("eingeklappt", fenster.eingeklappt);
         JsonArray offen = new JsonArray();
         fenster.offen.forEach(offen::add);
         eintrag.add("offen", offen);
         wurzel.add(fenster.kategorie.name(), eintrag);
      }

      return wurzel;
   }

   public static void laden(JsonObject wurzel) {
      anlegen();
      if (wurzel != null) {
         List<Fenster> neu = new ArrayList<>();
         for (Fenster fenster : FENSTER.values()) {
            boolean alterPlatz = fenster.kategorie == Category.EXTRAS && wurzel.has("EXTRAS")
               && wurzel.getAsJsonObject("EXTRAS").has("x") && wurzel.getAsJsonObject("EXTRAS").get("x").getAsFloat() == 502.0F
               && wurzel.getAsJsonObject("EXTRAS").get("y").getAsFloat() == 284.0F;
            if (!wurzel.has(fenster.kategorie.name()) || alterPlatz) {
               neu.add(fenster);
               continue;
            }
            if (wurzel.has(fenster.kategorie.name())) {
               JsonObject eintrag = wurzel.getAsJsonObject(fenster.kategorie.name());
               if (eintrag.has("x")) {
                  fenster.x = eintrag.get("x").getAsFloat();
               }

               if (eintrag.has("y")) {
                  fenster.y = eintrag.get("y").getAsFloat();
               }

               if (eintrag.has("eingeklappt")) {
                  fenster.eingeklappt = eintrag.get("eingeklappt").getAsBoolean();
               }

               fenster.offen.clear();
               if (eintrag.has("offen")) {
                  eintrag.getAsJsonArray("offen").forEach(e -> fenster.offen.add(e.getAsString()));
               }
            }
         }

         // Neue Kategorien (z. B. Extras), die es in der gespeicherten Anordnung noch nicht gab:
         // oben rechts neben die vorhandenen Fenster ihres Bereichs setzen, statt unten ausserhalb des Bildschirms.
         for (Fenster f : neu) {
            Fenster kuerzestes = null;
            float unten = Float.MAX_VALUE;
            for (Fenster g : FENSTER.values()) {
               if (g != f && !neu.contains(g) && g.kategorie.bereich() == f.kategorie.bereich()) {
                  float b = g.y + hoehe(g);
                  if (b < unten || b == unten && kuerzestes != null && g.x < kuerzestes.x) {
                     unten = b;
                     kuerzestes = g;
                  }
               }
            }
            if (kuerzestes != null) {
               f.x = kuerzestes.x;
               f.y = unten + 10.0F;
            }
         }
      }
   }
}