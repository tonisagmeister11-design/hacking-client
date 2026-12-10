package net.glowcube.client.module.agent;

import java.util.function.BooleanSupplier;
import net.glowcube.client.agent.AgentSteuerung;
import net.glowcube.client.agent.AgentWerte;
import net.glowcube.client.agent.Auftrag;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;

public abstract class AgentModul extends Module {
   public static final int MAX = 5;
   private final Auftrag auftrag;
   private final NumberSetting anzahl;
   private final ModeSetting auswahl;
   private final BooleanSetting leuchten;
   private final AgentModul.Slot[] slots = new AgentModul.Slot[6];
   private final boolean[] aktiv = new boolean[6];
   private final AgentWerte[] gesendet = new AgentWerte[6];
   private int letzteAnzahl;

   protected AgentModul(Auftrag auftrag, String beschreibung) {
      super(auftrag.anzeigename(), beschreibung, Category.AGENT);
      this.auftrag = auftrag;
      this.anzahl = this.register(new NumberSetting("Anzahl", "Wie viele Agenten dieser Art losgeschickt werden", 1.0, 1.0, 5.0, 1.0));
      String[] namen = new String[5];

      for (int i = 0; i < 5; i++) {
         namen[i] = "Agent " + (i + 1);
      }

      this.auswahl = this.register(new ModeSetting("Einstellen fuer", "Welchen Agenten du darunter einstellst", namen[0], namen))
         .sichtbarWenn(() -> this.anzahl() > 1);
      this.leuchten = this.register(new BooleanSetting("Leuchten", "Die Agenten leuchten - ihr Umriss ist durch Waende zu sehen", false));

      for (int n = 1; n <= 5; n++) {
         int nr = n;
         BooleanSupplier sichtbar = () -> this.gewaehlt() == nr;
         String vor = "#" + n + " ";
         AgentModul.Slot s = new AgentModul.Slot();
         s.art = this.artEinstellung(vor);
         if (s.art != null) {
            this.register(s.art).sichtbarWenn(sichtbar);
         }

         s.tempo = this.register(new NumberSetting(vor + "Tempo", "Wie schnell dieser Agent laeuft (1 = wie ein Spieler)", 2.0, 1.0, 4.0, 0.5))
            .sichtbarWenn(sichtbar);
         if (auftrag.baut()) {
            s.wert = this.register(new NumberSetting(vor + "Abbau-Tempo", "Wie viel schneller er abbaut als mit Diamantwerkzeug", 3.0, 1.0, 20.0, 1.0))
               .sichtbarWenn(sichtbar);
            s.xray = this.register(new BooleanSetting(vor + "X-Ray", "Sieht Zielbloecke durch Stein und geht direkt zu ihnen", true)).sichtbarWenn(sichtbar);
            s.xrayWeite = this.register(new NumberSetting(vor + "X-Ray-Weite", "Wie weit X-Ray reicht, in Chunks um den Agenten", 3.0, 1.0, 6.0, 1.0))
               .sichtbarWenn(sichtbar);
         } else if (auftrag == Auftrag.BAUMEISTER) {
            s.wert = this.register(new NumberSetting(vor + "Bau-Tempo", "Wie viele Bloecke er pro Sekunde setzt", 20.0, 1.0, 100.0, 1.0))
               .sichtbarWenn(sichtbar);
         } else if (auftrag == Auftrag.BAUER || auftrag == Auftrag.TUNNEL) {
            s.wert = this.register(new NumberSetting(vor + "Abbau-Tempo", "Wie viel schneller er arbeitet", 3.0, 1.0, 20.0, 1.0)).sichtbarWenn(sichtbar);
         }

         s.zahl = this.zahlEinstellung(vor);
         if (s.zahl != null) {
            this.register(s.zahl).sichtbarWenn(sichtbar);
         }

         this.slots[n] = s;
      }
   }

   public Auftrag auftrag() {
      return this.auftrag;
   }

   protected ModeSetting artEinstellung(String vor) {
      return null;
   }

   protected NumberSetting zahlEinstellung(String vor) {
      return null;
   }

   private int anzahl() {
      return this.anzahl.getInt();
   }

   private int gewaehlt() {
      int i = this.auswahl.modes().indexOf(this.auswahl.get()) + 1;
      return Math.max(1, Math.min(i, this.anzahl()));
   }

   private String art(int n) {
      return this.slots[n].art != null ? this.slots[n].art.get() : "";
   }

   private AgentWerte werte(int n) {
      AgentModul.Slot s = this.slots[n];
      return new AgentWerte(
         s.tempo.get(),
         s.wert != null ? s.wert.get() : 1.0,
         s.xray != null && s.xray.get(),
         s.xrayWeite != null ? s.xrayWeite.getInt() : 1,
         this.leuchten.get(),
         s.zahl != null ? s.zahl.getInt() : 0
      );
   }

   private boolean losschicken(int n) {
      this.gesendet[n] = this.werte(n);
      this.aktiv[n] = AgentSteuerung.starten(this.auftrag, n, this.art(n), this.gesendet[n]);
      return this.aktiv[n];
   }

   @Override
   public void onEnable() {
      boolean einer = false;

      for (int n = 1; n <= this.anzahl(); n++) {
         einer |= this.losschicken(n);
      }

      this.letzteAnzahl = this.anzahl();
      if (!einer) {
         this.setEnabledSilently(false);
      }
   }

   @Override
   public void onDisable() {
      AgentSteuerung.zurueck(this.auftrag, 0);

      for (int n = 1; n <= 5; n++) {
         this.aktiv[n] = false;
      }
   }

   @Override
   public void onTick() {
      int jetzt = this.anzahl();
      if (jetzt != this.letzteAnzahl) {
         for (int n = this.letzteAnzahl + 1; n <= jetzt; n++) {
            if (!this.aktiv[n]) {
               this.losschicken(n);
            }
         }

         for (int nx = jetzt + 1; nx <= this.letzteAnzahl; nx++) {
            if (this.aktiv[nx]) {
               AgentSteuerung.zurueck(this.auftrag, nx);
               this.aktiv[nx] = false;
            }
         }

         this.letzteAnzahl = jetzt;
      }

      for (int nxx = 1; nxx <= 5; nxx++) {
         if (this.aktiv[nxx]) {
            AgentWerte neu = this.werte(nxx);
            if (!neu.equals(this.gesendet[nxx])) {
               this.gesendet[nxx] = neu;
               AgentSteuerung.einstellen(this.auftrag, nxx, neu);
            }
         }
      }
   }

   public void agentBeendet(int n) {
      if (n >= 1 && n <= 5) {
         this.aktiv[n] = false;
      }

      for (int i = 1; i <= 5; i++) {
         if (this.aktiv[i]) {
            return;
         }
      }

      this.setEnabledSilently(false);
   }

   @Override
   public String hudSuffix() {
      int laufend = 0;

      for (int i = 1; i <= 5; i++) {
         if (this.aktiv[i]) {
            laufend++;
         }
      }

      return laufend > 1 ? "x" + laufend : null;
   }

   @Override
   public boolean bleibtNachWeltwechsel() {
      return false;
   }

   private static final class Slot {
      ModeSetting art;
      NumberSetting tempo;
      NumberSetting wert;
      BooleanSetting xray;
      NumberSetting xrayWeite;
      NumberSetting zahl;
   }
}
