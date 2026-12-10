package net.glowcube.client.gui;

import java.util.List;
import java.util.Locale;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.setting.TextListSetting;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.Render2D;
import net.glowcube.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class TextListScreen extends Screen {
   private static final float PANEL_B = 320.0F;
   private static final float ZEILE_H = 18.0F;
   private final Screen zurueck;
   private final TextListSetting liste;
   private String eingabe = "";

   public TextListScreen(Screen zurueck, TextListSetting liste) {
      super(Component.literal(liste.name()));
      this.zurueck = zurueck;
      this.liste = liste;
   }

   public boolean isPauseScreen() {
      return false;
   }

   private float panelX() {
      return this.width / 2.0F - 160.0F;
   }

   private float panelY() {
      return 48.0F;
   }

   private float panelH() {
      return Math.min((float)(this.height - 96), 90.0F + this.liste.size() * 18.0F);
   }


   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx) {
      // Seit 26.4 uebergibt Minecraft nur noch den Extractor; Mausposition steckt darin.
      this.extractRenderState(gfx, gfx.mouseX(), gfx.mouseY(), gfx.deltaTracker().getGameTimeDeltaPartialTick(false));
   }

   public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
      Render2D.rect(gfx, 0.0F, 0.0F, this.width, this.height, -939063280);
      float x = this.panelX();
      float y = this.panelY();
      float h = this.panelH();
      Render2D.glow(gfx, x, y, 320.0F, h, 8.0F, Theme.accentStart(), 5);
      Render2D.roundedRect(gfx, x, y, 320.0F, h, 8.0F, -233959400);
      Render2D.roundedOutline(gfx, x, y, 320.0F, h, 8.0F, 654311423);
      Render2D.textGradient(gfx, this.liste.name().toUpperCase(Locale.ROOT), x + 14.0F, y + 13.0F, Theme.accentStart(), Theme.accentEnd());
      Render2D.text(gfx, this.liste.description(), x + 14.0F, y + 27.0F, -11116939);
      float eingabeY = y + 44.0F;
      Render2D.roundedRect(gfx, x + 14.0F, eingabeY, 292.0F, 18.0F, 4.0F, -15460314);
      Render2D.roundedOutline(gfx, x + 14.0F, eingabeY, 292.0F, 18.0F, 4.0F, Theme.accentStart());
      String anzeige = this.eingabe.isEmpty() ? "Neue Zeile - Enter legt an" : this.eingabe + "_";
      Render2D.text(gfx, Render2D.clip(anzeige, 280), x + 20.0F, eingabeY + 5.0F, this.eingabe.isEmpty() ? -11116939 : -854529);
      float cursor = eingabeY + 26.0F;
      List<String> werte = this.liste.werte();

      for (int i = 0; i < werte.size() && !(cursor + 18.0F > y + h - 8.0F); i++) {
         boolean ueber = Render2D.hovered(mouseX, mouseY, x + 14.0F, cursor, 292.0F, 18.0F);
         Render2D.roundedRect(gfx, x + 14.0F, cursor, 292.0F, 16.0F, 3.0F, ueber ? -14999245 : -15460314);
         Render2D.text(gfx, Render2D.clip(werte.get(i), 264), x + 20.0F, cursor + 4.0F, -854529);
         Render2D.text(gfx, "x", x + 320.0F - 26.0F, cursor + 4.0F, ueber ? -41054 : -11116939);
         cursor += 18.0F;
      }

      Render2D.textCentered(gfx, "Esc schliesst", this.width / 2.0F, y + h - 14.0F, -11116939);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doppelklick) {
      float x = this.panelX();
      float cursor = this.panelY() + 70.0F;

      for (int i = 0; i < this.liste.size(); i++) {
         if (Render2D.hovered(event.x(), event.y(), x + 320.0F - 32.0F, cursor, 24.0F, 18.0F)) {
            this.liste.remove(i);
            GlowCubeClient.config().save();
            return true;
         }

         cursor += 18.0F;
      }

      return super.mouseClicked(event, doppelklick);
   }

   public boolean keyPressed(KeyEvent event) {
      int key = event.key();
      if (key == Netz.TASTE_RUECK) {
         if (!this.eingabe.isEmpty()) {
            this.eingabe = this.eingabe.substring(0, this.eingabe.length() - 1);
         }

         return true;
      } else if (key == Netz.TASTE_ENTER || key == Netz.TASTE_NUM_ENTER) {
         this.liste.add(this.eingabe);
         this.eingabe = "";
         GlowCubeClient.config().save();
         return true;
      } else if (key == Netz.TASTE_ESC) {
         this.onClose();
         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   public boolean charTyped(CharacterEvent event) {
      String zeichen = event.codepointAsString();
      if (!zeichen.isEmpty() && this.eingabe.length() < 240) {
         this.eingabe = this.eingabe + zeichen;
         return true;
      } else {
         return super.charTyped(event);
      }
   }

   public void onClose() {
      GlowCubeClient.config().save();
      Netz.bildschirmSetzen(this.zurueck);
   }
}
