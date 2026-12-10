package net.glowcube.client.extras;

import java.util.concurrent.CompletableFuture;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.Render2D;
import net.glowcube.client.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Kleiner Ladescreen fuer Punchy: Download/Umschalten und danach Neustart. */
public final class PunchyScreen extends Screen {
   private final Screen zurueck;
   private final boolean einschalten;
   private volatile double fortschritt;
   private volatile String status;
   private volatile String fehler;
   private volatile boolean fertig;
   private boolean knoepfe;

   public PunchyScreen(Screen zurueck, boolean einschalten) {
      super(Component.literal("Punchy"));
      this.zurueck = zurueck;
      this.einschalten = einschalten;
      if (einschalten) {
         this.status = "Punchy wird von Modrinth geladen ...";
         CompletableFuture.runAsync(() -> {
            try {
               this.status = PunchyVerwaltung.einschalten(w -> this.fortschritt = w);
               this.fortschritt = 1.0;
            } catch (Exception e) {
               this.fehler = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            this.fertig = true;
         });
      } else {
         PunchyVerwaltung.ausschalten();
         this.status = "Punchy wird beim Neustart abgeschaltet.";
         this.fortschritt = 1.0;
         this.fertig = true;
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public boolean shouldCloseOnEsc() {
      return this.fertig;
   }

   @Override
   public void onClose() {
      Netz.bildschirmSetzen(this.zurueck);
   }

   @Override
   public void tick() {
      if (this.fertig && !this.knoepfe) {
         this.knoepfe = true;
         int mitte = this.width / 2;
         int y = this.height / 2 + 50;
         if (this.fehler == null && PunchyVerwaltung.neustartNoetig()) {
            this.addRenderableWidget(Button.builder(Component.literal("Jetzt neu starten"), b -> this.neuStarten()).bounds(mitte - 152, y, 148, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("Spaeter"), b -> this.onClose()).bounds(mitte + 4, y, 148, 20).build());
         } else {
            this.addRenderableWidget(Button.builder(Component.literal("Zurueck"), b -> this.onClose()).bounds(mitte - 74, y, 148, 20).build());
         }
      }
   }

   private void neuStarten() {
      boolean automatisch = PunchyVerwaltung.beimBeendenVorbereiten(true);
      if (!automatisch) {
         this.status = "Bitte starte Minecraft jetzt selbst neu.";
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         mc.level.disconnect(Component.literal("Neustart fuer Punchy"));
      }
      mc.stop();
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx) {
      Render2D.rect(gfx, 0.0F, 0.0F, this.width, this.height, 0xE0101018);
      float b = 320.0F;
      float h = 110.0F;
      float x = this.width / 2.0F - b / 2.0F;
      float y = this.height / 2.0F - 70.0F;
      Render2D.glow(gfx, x, y, b, h, 8.0F, Theme.accentStart(), 5);
      Render2D.roundedRect(gfx, x, y, b, h, 8.0F, 0xF2101018);
      Render2D.roundedOutline(gfx, x, y, b, h, 8.0F, 0x27FFFFFF);
      Render2D.textGradient(gfx, this.einschalten ? "PUNCHY AKTIVIEREN" : "PUNCHY DEAKTIVIEREN", x + 14.0F, y + 12.0F, Theme.accentStart(), Theme.accentEnd());
      String zeile = this.fehler != null ? "Fehler: " + this.fehler : this.status;
      Render2D.text(gfx, Render2D.clip(zeile, (int)b - 28), x + 14.0F, y + 34.0F, this.fehler != null ? 0xFFFF6B6B : 0xFFF2F2F7);
      if (this.fehler == null && this.fertig && PunchyVerwaltung.neustartNoetig()) {
         Render2D.text(gfx, "Damit es wirkt, muss Minecraft neu starten.", x + 14.0F, y + 48.0F, 0xFF8A8A9E);
      }
      float balkenY = y + h - 28.0F;
      Render2D.roundedRect(gfx, x + 14.0F, balkenY, b - 28.0F, 8.0F, 4.0F, 0xFF2A2A36);
      float w = (float)((b - 28.0F) * Math.max(0.03, this.fortschritt));
      Render2D.roundedGradientH(gfx, x + 14.0F, balkenY, w, 8.0F, 4.0F, Theme.accentStart(), Theme.accentEnd());
      super.extractRenderState(gfx);
   }
}
