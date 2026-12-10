package net.glowcube.client.module.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.glowcube.client.agent.AgentStatus;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;

public final class AgentUebersicht extends HudModul {
   private static final String[] PFEILE = new String[]{"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
   private static final int ZEILE = 21;
   private final BooleanSetting hintergrund = this.register(new BooleanSetting("Hintergrund", "Dunkler Kasten hinter der Anzeige", true));
   private final List<String[]> zeilen = new ArrayList<>();

   public AgentUebersicht() {
      super("Agenten-Uebersicht", "HUD: alle deine Agenten mit Auftrag, Beute, Entfernung und Richtung", true, Category.AGENT);
   }

   @Override
   public void vorbereiten() {
      this.zeilen.clear();
      if (mc.player != null && mc.level != null) {
         String hier = mc.level.dimension().toString();

         for (AgentStatus s : AgentStatus.aktuell()) {
            if (s.besitzer() == null || s.besitzer().equals(mc.player.getUUID())) {
               String wo;
               if (!hier.contains(s.welt())) {
                  wo = "andere Dimension";
               } else {
                  double dx = s.x() - mc.player.getX();
                  double dz = s.z() - mc.player.getZ();
                  int meter = (int)Math.round(Math.sqrt(dx * dx + dz * dz));
                  double winkel = Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot();
                  int stufe = Math.floorMod((int)Math.round(winkel / 45.0), 8);
                  wo = meter + "m " + PFEILE[stufe] + "  Y " + Math.round(s.y());
               }

               String beute = s.auftrag().equals("WAECHTER")
                  ? s.beute() + " besiegt"
                  : (s.auftrag().equals("BAUMEISTER") ? s.beute() + " gesetzt" : s.beute() + " Items");
               this.zeilen.add(new String[]{s.titel(), String.format(Locale.ROOT, "%s · %s · %s", s.zustand(), beute, wo)});
            }
         }
      }
   }

   @Override
   public float breite(HudZeichner z) {
      float w = z.breite("Agenten");

      for (String[] zeile : this.zeilen) {
         w = Math.max(w, (float)Math.max(z.breite(zeile[0]), z.breite(zeile[1])));
      }

      return w + 8.0F;
   }

   @Override
   public float hoehe() {
      return this.zeilen.isEmpty() ? 0.0F : 12 + this.zeilen.size() * 21;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      if (!this.zeilen.isEmpty()) {
         if (this.hintergrund.get()) {
            z.rundRect(x, y, this.breite(z), this.hoehe(), 3.0F, -1726999520);
         }

         z.text("Agenten (" + this.zeilen.size() + ")", x + 4.0F, y + 2.0F, -10496001, true);

         for (int i = 0; i < this.zeilen.size(); i++) {
            float zy = y + 13.0F + i * 21;
            z.text(this.zeilen.get(i)[0], x + 4.0F, zy, -854529, true);
            z.text(this.zeilen.get(i)[1], x + 4.0F, zy + 9.0F, -7695444, true);
         }
      }
   }

   @Override
   public boolean bleibtNachWeltwechsel() {
      return true;
   }
}
