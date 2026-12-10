package net.glowcube.client.module.hud;

import java.util.ArrayList;
import java.util.List;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.minecraft.server.packs.repository.Pack;

public final class RessourcenpaketeHud extends HudModul {
   private final List<String> namen = new ArrayList<>();

   public RessourcenpaketeHud() {
      super("Ressourcenpakete", "Zeigt die aktiven Ressourcenpakete", false);
   }

   @Override
   public void vorbereiten() {
      this.namen.clear();

      for (Pack pack : mc.getResourcePackRepository().getSelectedPacks()) {
         String id = pack.getId();
         if (!id.equals("vanilla") && !id.equals("fabric") && !id.startsWith("fabric-") && !id.equals("mod_resources")) {
            this.namen.add(pack.getTitle().getString());
         }
      }
   }

   @Override
   public float breite(HudZeichner z) {
      float w = 0.0F;

      for (String n : this.namen) {
         w = Math.max(w, (float)z.breite(n));
      }

      return w + 8.0F;
   }

   @Override
   public float hoehe() {
      return this.namen.isEmpty() ? 0.0F : this.namen.size() * 11 + 2;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      z.rundRect(x, y, this.breite(z), this.hoehe(), 3.0F, -1726999520);

      for (int i = 0; i < this.namen.size(); i++) {
         z.text(this.namen.get(i), x + 4.0F, y + 2.0F + i * 11, -854529, true);
      }
   }
}
