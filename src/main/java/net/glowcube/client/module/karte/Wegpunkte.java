package net.glowcube.client.module.karte;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.core.setting.TextListSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.glowcube.client.render.WeltRender;
import net.glowcube.client.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Wegpunkte extends HudModul {
   private static final String[] PFEILE = new String[]{"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
   private static Wegpunkte instanz;
   private final TextListSetting liste = this.register(new TextListSetting("Liste", "Gespeicherte Wegpunkte: welt|dimension|name|x|y|z"));
   private final NumberSetting imHud = this.register(new NumberSetting("Im HUD", "Wie viele der naechsten Wegpunkte im HUD stehen", 5.0, 0.0, 12.0, 1.0));
   private final BooleanSetting saeule = this.register(new BooleanSetting("Lichtsaeule", "Wegpunkte in der Welt als Saeule zeigen", true));
   private final BooleanSetting tracer = this.register(new BooleanSetting("Tracer", "Linie vom Fadenkreuz zum Wegpunkt", false));
   private final NumberSetting sichtweite = this.register(
      new NumberSetting("Sichtweite", "Bis zu dieser Entfernung stehen Saeulen in der Welt", 2000.0, 50.0, 30000.0, 50.0)
   );
   private final List<String> zeilen = new ArrayList<>();
   private final List<Integer> farben = new ArrayList<>();

   public Wegpunkte() {
      super("Wegpunkte", "Benannte Orte mit Saeule, Entfernung und Richtung", true, Category.KARTE);
      instanz = this;
   }

   public static List<Wegpunkte.Punkt> alle() {
      List<Wegpunkte.Punkt> punkte = new ArrayList<>();
      if (instanz == null) {
         return punkte;
      } else {
         for (String zeile : instanz.liste.werte()) {
            Wegpunkte.Punkt p = Wegpunkte.Punkt.lesen(zeile);
            if (p != null) {
               punkte.add(p);
            }
         }

         return punkte;
      }
   }

   public static List<Wegpunkte.Punkt> hier() {
      String welt = weltKennung();
      String dim = dimKennung();
      List<Wegpunkte.Punkt> punkte = new ArrayList<>();

      for (Wegpunkte.Punkt p : alle()) {
         if (p.welt().equals(welt) && p.dim().equals(dim)) {
            punkte.add(p);
         }
      }

      return punkte;
   }

   public static String weltKennung() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getCurrentServer() != null) {
         return mc.getCurrentServer().ip.replace("|", "");
      } else {
         return mc.getSingleplayerServer() != null ? "sp:" + mc.getSingleplayerServer().getWorldData().getLevelName().replace("|", "") : "?";
      }
   }

   public static String dimKennung() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return "?";
      } else {
         String text = mc.level.dimension().toString();
         int schraeg = text.lastIndexOf(47);
         String teil = schraeg >= 0 ? text.substring(schraeg + 1) : text;
         teil = teil.replace("]", "").trim();
         int doppelpunkt = teil.indexOf(58);
         return doppelpunkt >= 0 ? teil.substring(doppelpunkt + 1) : teil;
      }
   }

   public static int farbe(String name) {
      float farbton = Math.abs(name.hashCode()) % 360 / 360.0F;
      return 0xFF000000 | Color.HSBtoRGB(farbton, 0.65F, 1.0F) & 16777215;
   }

   public static String hinzufuegen(String name, int x, int y, int z) {
      if (instanz == null) {
         return "Wegpunkte nicht geladen.";
      } else {
         String sauber = name.replace("|", "").trim();
         if (sauber.isEmpty()) {
            return "Der Wegpunkt braucht einen Namen.";
         } else {
            entfernenStill(sauber);
            instanz.liste.add(new Wegpunkte.Punkt(weltKennung(), dimKennung(), sauber, x, y, z).speichern());
            speichern();
            return "Wegpunkt \"" + sauber + "\" bei " + x + " " + y + " " + z + " gesetzt.";
         }
      }
   }

   public static String entfernen(String name) {
      return entfernenStill(name) ? speichernUnd("Wegpunkt \"" + name + "\" geloescht.") : "Keinen Wegpunkt \"" + name + "\" in dieser Welt gefunden.";
   }

   private static String speichernUnd(String text) {
      speichern();
      return text;
   }

   private static boolean entfernenStill(String name) {
      if (instanz == null) {
         return false;
      } else {
         String welt = weltKennung();
         String dim = dimKennung();
         List<String> werte = instanz.liste.werte();

         for (int i = werte.size() - 1; i >= 0; i--) {
            Wegpunkte.Punkt p = Wegpunkte.Punkt.lesen(werte.get(i));
            if (p != null && p.welt().equals(welt) && p.dim().equals(dim) && p.name().equalsIgnoreCase(name)) {
               instanz.liste.remove(i);
               return true;
            }
         }

         return false;
      }
   }

   public static Wegpunkte.Punkt finden(String name) {
      for (Wegpunkte.Punkt p : hier()) {
         if (p.name().equalsIgnoreCase(name)) {
            return p;
         }
      }

      return null;
   }

   public static String auflisten() {
      List<Wegpunkte.Punkt> punkte = hier();
      if (punkte.isEmpty()) {
         return "Keine Wegpunkte in dieser Welt. /wp add <name> legt einen an.";
      } else {
         StringBuilder sb = new StringBuilder("Wegpunkte hier:");

         for (Wegpunkte.Punkt p : punkte) {
            sb.append("\n  ")
               .append(p.name())
               .append(": ")
               .append(p.x())
               .append(' ')
               .append(p.y())
               .append(' ')
               .append(p.z())
               .append(" (")
               .append(entfernung(p))
               .append("m)");
         }

         return sb.toString();
      }
   }

   public static String teleport(String name) {
      Wegpunkte.Punkt p = finden(name);
      Minecraft mc = Minecraft.getInstance();
      if (p != null && mc.player != null) {
         mc.player.connection.sendCommand("tp @s " + p.x() + ".5 " + p.y() + " " + p.z() + ".5");
         return "Teleport zu \"" + p.name() + "\" angefragt (braucht Cheats bzw. OP).";
      } else {
         return "Keinen Wegpunkt \"" + name + "\" in dieser Welt gefunden.";
      }
   }

   private static void speichern() {
      try {
         GlowCubeClient.config().save();
      } catch (Throwable var1) {
      }
   }

   static int entfernung(Wegpunkte.Punkt p) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return 0;
      } else {
         double dx = p.x() + 0.5 - mc.player.getX();
         double dy = p.y() - mc.player.getY();
         double dz = p.z() + 0.5 - mc.player.getZ();
         return (int)Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
      }
   }

   static String pfeil(Wegpunkte.Punkt p) {
      Minecraft mc = Minecraft.getInstance();
      double dx = p.x() + 0.5 - mc.player.getX();
      double dz = p.z() + 0.5 - mc.player.getZ();
      double zielGier = Math.toDegrees(Math.atan2(-dx, dz));
      double relativ = ((zielGier - mc.player.getYRot()) % 360.0 + 540.0) % 360.0 - 180.0;
      int i = (int)Math.round(relativ / 45.0);
      return PFEILE[(i % 8 + 8) % 8];
   }

   @Override
   public void onWorldRender(WeltRender render) {
      if (this.saeule.get() || this.tracer.get()) {
         for (Wegpunkte.Punkt p : hier()) {
            if (!(entfernung(p) > this.sichtweite.get())) {
               int f = farbe(p.name());
               if (this.saeule.get()) {
                  render.box(new AABB(p.x(), p.y(), p.z(), p.x() + 1, p.y() + 1, p.z() + 1), f, true);
                  Vec3 unten = new Vec3(p.x() + 0.5, p.y() + 1, p.z() + 0.5);
                  render.linie(unten, unten.add(0.0, 120.0, 0.0), ColorUtil.fade(f, 0.8F));
               }

               if (this.tracer.get()) {
                  render.tracer(new Vec3(p.x() + 0.5, p.y() + 0.5, p.z() + 0.5), f);
               }
            }
         }
      }
   }

   @Override
   public void vorbereiten() {
      this.zeilen.clear();
      this.farben.clear();
      if (Minecraft.getInstance().player != null && this.imHud.getInt() != 0) {
         List<Wegpunkte.Punkt> punkte = hier();
         punkte.sort(Comparator.comparingInt(Wegpunkte::entfernung));

         for (int i = 0; i < Math.min(this.imHud.getInt(), punkte.size()); i++) {
            Wegpunkte.Punkt p = punkte.get(i);
            int m = entfernung(p);
            String weite = m >= 1000 ? String.format(Locale.ROOT, "%.1fkm", m / 1000.0) : m + "m";
            this.zeilen.add(pfeil(p) + " " + p.name() + "  " + weite);
            this.farben.add(farbe(p.name()));
         }
      }
   }

   @Override
   public float breite(HudZeichner z) {
      float w = 60.0F;

      for (String zeile : this.zeilen) {
         w = Math.max(w, (float)(z.breite(zeile) + 8));
      }

      return w;
   }

   @Override
   public float hoehe() {
      return this.zeilen.isEmpty() ? 0.0F : this.zeilen.size() * 10 + 4;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      z.rundRect(x, y, this.breite(z), this.hoehe(), 3.0F, -1726999520);

      for (int i = 0; i < this.zeilen.size(); i++) {
         z.text(this.zeilen.get(i), x + 4.0F, y + 3.0F + i * 10, this.farben.get(i), true);
      }
   }

   public record Punkt(String welt, String dim, String name, int x, int y, int z) {
      String speichern() {
         return this.welt + "|" + this.dim + "|" + this.name + "|" + this.x + "|" + this.y + "|" + this.z;
      }

      static Wegpunkte.Punkt lesen(String zeile) {
         String[] teile = zeile.split("\\|");
         if (teile.length != 6) {
            return null;
         } else {
            try {
               return new Wegpunkte.Punkt(
                  teile[0], teile[1], teile[2], Integer.parseInt(teile[3].trim()), Integer.parseInt(teile[4].trim()), Integer.parseInt(teile[5].trim())
               );
            } catch (NumberFormatException var3) {
               return null;
            }
         }
      }
   }
}
