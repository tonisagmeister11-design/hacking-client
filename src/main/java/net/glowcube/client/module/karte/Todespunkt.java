package net.glowcube.client.module.karte;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.hud.Meldungen;
import net.glowcube.client.render.Netz;
import net.minecraft.network.chat.Component;

public final class Todespunkt extends Module {
   private final NumberSetting behalten = this.register(new NumberSetting("Behalten", "So viele Todespunkte je Welt bleiben gespeichert", 3.0, 1.0, 10.0, 1.0));
   private boolean warTot;

   public Todespunkt() {
      super("Todespunkt", "Merkt sich, wo du gestorben bist", Category.KARTE);
   }

   @Override
   public void onTick() {
      boolean tot = this.player().isDeadOrDying();
      if (tot && !this.warTot) {
         int x = this.player().getBlockX();
         int y = this.player().getBlockY();
         int z = this.player().getBlockZ();
         String name = "Tod-" + LocalTime.now().format(DateTimeFormatter.ofPattern("HH.mm.ss"));
         this.aufraeumen();
         Wegpunkte.hinzufuegen(name, x, y, z);
         Netz.nachricht(Component.literal("[GlowCube] Gestorben bei " + x + " " + y + " " + z + " - als Wegpunkt \"" + name + "\" gespeichert."), false);
         Meldungen.melden("Todespunkt: " + x + " " + y + " " + z, -41107);
      }

      this.warTot = tot;
   }

   private void aufraeumen() {
      List<Wegpunkte.Punkt> tode = Wegpunkte.hier().stream().filter(p -> p.name().startsWith("Tod-")).toList();

      for (int i = 0; i <= tode.size() - this.behalten.getInt(); i++) {
         Wegpunkte.entfernen(tode.get(i).name());
      }
   }

   @Override
   public boolean bleibtNachWeltwechsel() {
      return true;
   }
}
