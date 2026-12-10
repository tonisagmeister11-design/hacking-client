package net.glowcube.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BlockListSetting;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.core.setting.Setting;
import net.glowcube.client.core.setting.TextListSetting;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.ColorUtil;
import net.glowcube.client.util.Render2D;
import net.glowcube.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ClickGuiScreen extends Screen {
   private static final float FENSTER_B = 150.0F;
   private static final float TITEL_H = 20.0F;
   private static final float ZEILE_H = 16.0F;
   private static final float REGLER_H = 24.0F;
   private static final float RAND = 6.0F;
   private Fenster gezogen;
   private float griffX;
   private float griffY;
   private NumberSetting regler;
   private float reglerX;
   private float reglerBreite;
   private Module belegt;
   private String suche = "";
   private boolean sucheAktiv;
   private Category.Bereich bereich;
   private final List<ClickGuiScreen.Treffer> treffer = new ArrayList<>();

   public ClickGuiScreen() {
      super(Component.literal("GlowCube"));
   }

   public boolean isPauseScreen() {
      return false;
   }


   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx) {
      // Seit 26.4 uebergibt Minecraft nur noch den Extractor; Mausposition steckt darin.
      this.extractRenderState(gfx, gfx.mouseX(), gfx.mouseY(), gfx.deltaTracker().getGameTimeDeltaPartialTick(false));
   }

   public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
      this.treffer.clear();
      Render2D.rect(gfx, 0.0F, 0.0F, this.width, this.height, -939063280);
      this.kopfzeile(gfx, mouseX, mouseY);
      if (this.bereich == null) {
         this.bereichWahlZeichnen(gfx, mouseX, mouseY);
      } else if (!this.suche.isEmpty()) {
         this.sucheZeichnen(gfx, mouseX, mouseY);
      } else {
         if (this.gezogen == null) {
            Layout.einpassen(this.bereich, this.width);
         }
         for (Fenster fenster : Layout.imBereich(this.bereich)) {
            this.fensterZeichnen(gfx, fenster, mouseX, mouseY);
         }
      }

      this.fusszeile(gfx);
      if (this.belegt != null) {
         this.hinweis(gfx, "Taste fuer " + this.belegt.name() + " druecken - Esc loescht die Belegung");
      }
   }

   private void kopfzeile(GuiGraphicsExtractor gfx, int mouseX, int mouseY) {
      Render2D.rect(gfx, 0.0F, 0.0F, this.width, 30.0F, -233959400);
      Render2D.rect(gfx, 0.0F, 29.0F, this.width, 1.0F, 654311423);
      Render2D.textGradient(gfx, "GLOWCUBE", 14.0F, 11.0F, Theme.accentStart(), Theme.accentEnd());
      if (this.bereich != null) {
         String zurText = "‹ " + this.bereich.label();
         float zurB = Render2D.width(zurText) + 16;
         float zurX = 20 + Render2D.width("GLOWCUBE") + 12;
         boolean zurUeber = Render2D.hovered(mouseX, mouseY, zurX, 7.0F, zurB, 16.0F);
         Render2D.roundedRect(gfx, zurX, 7.0F, zurB, 16.0F, 4.0F, zurUeber ? -14999245 : -15460314);
         Render2D.roundedOutline(gfx, zurX, 7.0F, zurB, 16.0F, 4.0F, zurUeber ? Theme.accentStart() : 352321535);
         Render2D.text(gfx, zurText, zurX + 8.0F, 11.0F, zurUeber ? -854529 : -7695444);
         this.treffer.add(new ClickGuiScreen.Treffer(zurX, 7.0F, zurB, 16.0F, null, null, null, ClickGuiScreen.Art.ZURUECK));
         float suchX = this.width / 2.0F - 90.0F;
         Render2D.roundedRect(gfx, suchX, 7.0F, 180.0F, 16.0F, 4.0F, this.sucheAktiv ? -14999245 : -15460314);
         Render2D.roundedOutline(gfx, suchX, 7.0F, 180.0F, 16.0F, 4.0F, this.sucheAktiv ? Theme.accentStart() : 352321535);
         String text = this.suche.isEmpty() ? "Suchen ..." : this.suche;
         Render2D.text(gfx, Render2D.clip(text, 168), suchX + 6.0F, 11.0F, this.suche.isEmpty() ? -11116939 : -854529);
         int an = GlowCubeClient.modules().enabled().size();
         int alle = GlowCubeClient.modules().all().size();
         String zaehler = an + " von " + alle + " aktiv";
         Render2D.text(gfx, zaehler, this.width - 14 - Render2D.width(zaehler), 11.0F, -7695444);
      }
   }

   private void fusszeile(GuiGraphicsExtractor gfx) {
      Render2D.rect(gfx, 0.0F, this.height - 22, this.width, 22.0F, -233959400);
      Render2D.rect(gfx, 0.0F, this.height - 22, this.width, 1.0F, 654311423);
      String links = "Links schaltet - Rechts oeffnet Einstellungen - Mitte belegt die Taste";
      Render2D.text(gfx, links, 14.0F, this.height - 15, -11116939);
      String rechts = GlowCubeClient.target();
      Render2D.text(gfx, rechts, this.width - 14 - Render2D.width(rechts), this.height - 15, -7695444);
   }

   private void hinweis(GuiGraphicsExtractor gfx, String text) {
      float breite = Render2D.width(text) + 20;
      float x = this.width / 2.0F - breite / 2.0F;
      float y = this.height / 2.0F - 14.0F;
      Render2D.glow(gfx, x, y, breite, 28.0F, 6.0F, Theme.accentStart(), 4);
      Render2D.roundedRect(gfx, x, y, breite, 28.0F, 6.0F, -15394522);
      Render2D.roundedOutline(gfx, x, y, breite, 28.0F, 6.0F, Theme.accentStart());
      Render2D.textCentered(gfx, text, this.width / 2.0F, y + 10.0F, -854529);
   }

   private void bereichWahlZeichnen(GuiGraphicsExtractor gfx, int mouseX, int mouseY) {
      Render2D.textCentered(gfx, "Waehle einen Bereich", this.width / 2.0F, 70.0F, -7695444);
      float breite = 220.0F;
      float hoehe = 150.0F;
      float luecke = 30.0F;
      float gesamt = breite * 2.0F + luecke;
      float x0 = this.width / 2.0F - gesamt / 2.0F;
      float y0 = this.height / 2.0F - hoehe / 2.0F;
      this.kachel(gfx, mouseX, mouseY, x0, y0, breite, hoehe, Category.Bereich.HACKS, "Combat, Movement, Render & mehr", ClickGuiScreen.Art.WAHL_HACKS);
      this.kachel(
         gfx, mouseX, mouseY, x0 + breite + luecke, y0, breite, hoehe, Category.Bereich.KEIN_HACK, "Performance, HUD & Optik", ClickGuiScreen.Art.WAHL_KEIN
      );
   }

   private void kachel(
      GuiGraphicsExtractor gfx, int mouseX, int mouseY, float x, float y, float w, float h, Category.Bereich bereich, String untertitel, ClickGuiScreen.Art art
   ) {
      boolean ueber = Render2D.hovered(mouseX, mouseY, x, y, w, h);
      int akzent = bereich.color();
      if (ueber) {
         Render2D.glow(gfx, x, y, w, h, 10.0F, akzent, 5);
      }

      Render2D.roundedRect(gfx, x, y, w, h, 10.0F, ueber ? -15394522 : -233959400);
      Render2D.roundedOutline(gfx, x, y, w, h, 10.0F, ueber ? akzent : 352321535);
      Render2D.rect(gfx, x + 18.0F, y + 46.0F, w - 36.0F, 2.0F, ColorUtil.fade(akzent, 0.9F));
      Render2D.textCentered(gfx, bereich.label().toUpperCase(Locale.ROOT), x + w / 2.0F, y + 28.0F, -854529);
      Render2D.textCentered(gfx, Render2D.clip(untertitel, (int)w - 24), x + w / 2.0F, y + 64.0F, -7695444);
      int anzahl = 0;

      for (Module modul : GlowCubeClient.modules().all()) {
         if (modul.category().bereich() == bereich) {
            anzahl++;
         }
      }

      Render2D.textCentered(gfx, anzahl + (anzahl == 1 ? " Funktion" : " Funktionen"), x + w / 2.0F, y + h - 26.0F, akzent);
      this.treffer.add(new ClickGuiScreen.Treffer(x, y, w, h, null, null, null, art));
   }

   private void fensterZeichnen(GuiGraphicsExtractor gfx, Fenster fenster, int mouseX, int mouseY) {
      List<Module> module = GlowCubeClient.modules().inCategory(fenster.kategorie);
      float x = fenster.x;
      float y = fenster.y;
      int farbe = fenster.kategorie.color();
      boolean titelUeber = Render2D.hovered(mouseX, mouseY, x, y, 150.0F, 20.0F);
      Render2D.roundedRect(gfx, x, y, 150.0F, 20.0F, 5.0F, -15394522);
      Render2D.rect(gfx, x + 1.0F, y + 20.0F - 2.0F, 148.0F, 2.0F, ColorUtil.fade(farbe, 0.9F));
      Render2D.text(gfx, fenster.kategorie.icon(), x + 7.0F, y + 6.0F, farbe);
      Render2D.text(gfx, fenster.kategorie.label().toUpperCase(Locale.ROOT), x + 20.0F, y + 6.0F, titelUeber ? -854529 : -7695444);
      String pfeil = fenster.eingeklappt ? "+" : "-";
      Render2D.text(gfx, pfeil, x + 150.0F - 12.0F, y + 6.0F, -7695444);
      this.treffer.add(new ClickGuiScreen.Treffer(x, y, 150.0F, 20.0F, null, null, fenster, ClickGuiScreen.Art.TITEL));
      if (fenster.eingeklappt) {
         fenster.hoehe = 20.0F;
      } else {
         float cursor = y + 20.0F + 3.0F;
         float koerperStart = cursor;

         for (Module module1 : module) {
            cursor = this.modulZeichnen(gfx, fenster, module1, x, cursor, mouseX, mouseY);
         }

         fenster.hoehe = 20.0F + (cursor - koerperStart) + 3.0F;
      }
   }

   private float modulZeichnen(GuiGraphicsExtractor gfx, Fenster fenster, Module module, float x, float y, int mouseX, int mouseY) {
      boolean ueber = Render2D.hovered(mouseX, mouseY, x, y, 150.0F, 16.0F);
      boolean an = module.isEnabled();
      int farbe = fenster.kategorie.color();
      Render2D.rect(gfx, x, y, 150.0F, 16.0F, an ? ColorUtil.fade(farbe, 0.18F) : (ueber ? -14999245 : -15460314));
      if (an) {
         Render2D.rect(gfx, x, y, 2.0F, 16.0F, farbe);
      }

      Render2D.text(gfx, Render2D.clip(module.name(), 96), x + 8.0F, y + 4.0F, an ? -854529 : -7695444);
      String rechts = module.hasKey() ? module.keyName() : "";
      if (this.belegt == module) {
         rechts = "...";
      }

      if (!rechts.isEmpty()) {
         Render2D.text(gfx, rechts, x + 150.0F - 8.0F - Render2D.width(rechts), y + 4.0F, -11116939);
      }

      this.treffer.add(new ClickGuiScreen.Treffer(x, y, 150.0F, 16.0F, module, null, fenster, ClickGuiScreen.Art.MODUL));
      float cursor = y + 16.0F + 1.0F;
      if (!fenster.istOffen(module)) {
         return cursor;
      } else {
         for (Setting setting : module.settings()) {
            if (setting.sichtbar()) {
               cursor = this.einstellungZeichnen(gfx, fenster, module, setting, x, cursor, mouseX, mouseY);
            }
         }

         Render2D.rect(gfx, x + 6.0F, cursor, 138.0F, 1.0F, 352321535);
         return cursor + 3.0F;
      }
   }

   private float einstellungZeichnen(GuiGraphicsExtractor gfx, Fenster fenster, Module module, Setting setting, float x, float y, int mouseX, int mouseY) {
      float innenX = x + 6.0F;
      float innenB = 138.0F;
      Render2D.rect(gfx, x, y, 150.0F, zeilenHoehe(setting), -16052972);
      if (setting instanceof BooleanSetting schalter) {
         boolean ueber = Render2D.hovered(mouseX, mouseY, x, y, 150.0F, 16.0F);
         Render2D.text(gfx, Render2D.clip(setting.name(), 108), innenX, y + 4.0F, ueber ? -854529 : -7695444);
         float kx = x + 150.0F - 6.0F - 16.0F;
         Render2D.roundedRect(gfx, kx, y + 3.0F, 16.0F, 9.0F, 4.0F, schalter.get() ? Theme.accentStart() : 654311423);
         Render2D.roundedRect(gfx, schalter.get() ? kx + 8.0F : kx + 1.0F, y + 4.0F, 7.0F, 7.0F, 3.0F, -854529);
         this.treffer.add(new ClickGuiScreen.Treffer(x, y, 150.0F, 16.0F, module, setting, fenster, ClickGuiScreen.Art.SCHALTER));
         return y + 16.0F;
      } else if (setting instanceof ModeSetting auswahl) {
         boolean ueber = Render2D.hovered(mouseX, mouseY, x, y, 150.0F, 16.0F);
         Render2D.text(gfx, Render2D.clip(setting.name(), 76), innenX, y + 4.0F, ueber ? -854529 : -7695444);
         String wert = auswahl.get();
         Render2D.text(gfx, Render2D.clip(wert, 60), x + 150.0F - 6.0F - Render2D.width(Render2D.clip(wert, 60)), y + 4.0F, Theme.accentStart());
         this.treffer.add(new ClickGuiScreen.Treffer(x, y, 150.0F, 16.0F, module, setting, fenster, ClickGuiScreen.Art.AUSWAHL));
         return y + 16.0F;
      } else if (setting instanceof NumberSetting zahl) {
         Render2D.text(gfx, Render2D.clip(setting.name(), 90), innenX, y + 3.0F, -7695444);
         String wert = zahl.display();
         Render2D.text(gfx, wert, x + 150.0F - 6.0F - Render2D.width(wert), y + 3.0F, -854529);
         float bahnY = y + 15.0F;
         Render2D.roundedRect(gfx, innenX, bahnY, innenB, 3.0F, 1.5F, 654311423);
         float gefuellt = (float)(innenB * zahl.ratio());
         Render2D.roundedGradientH(gfx, innenX, bahnY, Math.max(gefuellt, 2.0F), 3.0F, 1.5F, Theme.accentStart(), Theme.accentEnd());
         Render2D.roundedRect(gfx, innenX + gefuellt - 2.0F, bahnY - 2.0F, 4.0F, 7.0F, 2.0F, -854529);
         this.treffer.add(new ClickGuiScreen.Treffer(innenX, y, innenB, 24.0F, module, setting, fenster, ClickGuiScreen.Art.REGLER));
         return y + 24.0F;
      } else {
         String beschriftung;
         if (setting instanceof BlockListSetting liste) {
            beschriftung = setting.name() + " (" + liste.size() + ")";
         } else if (setting instanceof TextListSetting liste) {
            beschriftung = setting.name() + " (" + liste.size() + ")";
         } else {
            beschriftung = setting.name();
         }

         boolean ueber = Render2D.hovered(mouseX, mouseY, x, y, 150.0F, 16.0F);
         Render2D.roundedRect(gfx, innenX, y + 2.0F, innenB, 12.0F, 3.0F, ueber ? -14999245 : -15460314);
         Render2D.textCentered(gfx, Render2D.clip(beschriftung, (int)innenB - 8), x + 75.0F, y + 4.0F, ueber ? -854529 : -7695444);
         this.treffer.add(new ClickGuiScreen.Treffer(x, y, 150.0F, 16.0F, module, setting, fenster, ClickGuiScreen.Art.LISTE));
         return y + 16.0F;
      }
   }

   private static float zeilenHoehe(Setting setting) {
      return setting instanceof NumberSetting ? 24.0F : 16.0F;
   }

   private void sucheZeichnen(GuiGraphicsExtractor gfx, int mouseX, int mouseY) {
      List<Module> gefunden = new ArrayList<>();
      String muster = this.suche.toLowerCase(Locale.ROOT);

      for (Module module : GlowCubeClient.modules().all()) {
         if (module.category().bereich() == this.bereich
            && (module.name().toLowerCase(Locale.ROOT).contains(muster) || module.description().toLowerCase(Locale.ROOT).contains(muster))) {
            gefunden.add(module);
         }
      }

      float x = this.width / 2.0F - 75.0F;
      float y = 44.0F;
      Render2D.roundedRect(gfx, x, y, 150.0F, 20.0F, 5.0F, -15394522);
      Render2D.text(gfx, gefunden.size() + " Treffer", x + 8.0F, y + 6.0F, -7695444);
      float cursor = y + 20.0F + 3.0F;

      for (Module modulex : gefunden) {
         if (cursor > this.height - 40) {
            Render2D.text(gfx, "...", x + 8.0F, cursor, -11116939);
            break;
         }

         cursor = this.modulZeichnen(gfx, Layout.fuer(modulex.category()), modulex, x, cursor, mouseX, mouseY);
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doppelklick) {
      double mx = event.x();
      double my = event.y();
      int knopf = knopf(event);
      if (this.belegt != null) {
         return true;
      } else {
         if (this.bereich != null) {
            float suchX = this.width / 2.0F - 90.0F;
            if (Render2D.hovered(mx, my, suchX, 7.0F, 180.0F, 16.0F)) {
               this.sucheAktiv = true;
               return true;
            }

            this.sucheAktiv = false;
         }

         for (int i = this.treffer.size() - 1; i >= 0; i--) {
            ClickGuiScreen.Treffer t = this.treffer.get(i);
            if (Render2D.hovered(mx, my, t.x(), t.y(), t.w(), t.h())) {
               return this.behandeln(t, knopf, mx, my);
            }
         }

         return super.mouseClicked(event, doppelklick);
      }
   }

   static int knopf(MouseButtonEvent event) {
      int roh = event.button();
      if (roh == 1) {
         return 0;
      } else if (roh == 3) {
         return 1;
      } else {
         return roh == 2 ? 2 : roh;
      }
   }

   private boolean behandeln(ClickGuiScreen.Treffer t, int knopf, double mx, double my) {
      switch (t.art()) {
         case TITEL:
            if (knopf == 1) {
               t.fenster().eingeklappt = !t.fenster().eingeklappt;
               this.speichern();
            } else {
               this.gezogen = t.fenster();
               this.griffX = (float)mx - t.fenster().x;
               this.griffY = (float)my - t.fenster().y;
            }

            return true;
         case MODUL:
            if (knopf == 0) {
               t.module().toggle();
            } else if (knopf == 1) {
               t.fenster().umschalten(t.module());
            } else if (knopf == 2) {
               this.belegt = t.module();
            }

            this.speichern();
            return true;
         case SCHALTER:
            ((BooleanSetting)t.setting()).toggle();
            this.speichern();
            return true;
         case REGLER:
            this.regler = (NumberSetting)t.setting();
            this.reglerX = t.x();
            this.reglerBreite = t.w();
            this.reglerSetzen(mx);
            return true;
         case AUSWAHL:
            ((ModeSetting)t.setting()).cycle(knopf == 1 ? -1 : 1);
            this.speichern();
            return true;
         case LISTE:
            if (t.setting() instanceof BlockListSetting liste) {
               Netz.bildschirmSetzen(new BlockListScreen(this, liste));
            } else if (t.setting() instanceof TextListSetting liste) {
               Netz.bildschirmSetzen(new TextListScreen(this, liste));
            }

            return true;
         case WAHL_HACKS:
            this.bereich = Category.Bereich.HACKS;
            return true;
         case WAHL_KEIN:
            this.bereich = Category.Bereich.KEIN_HACK;
            return true;
         case ZURUECK:
            this.bereich = null;
            this.suche = "";
            this.sucheAktiv = false;
            return true;
         default:
            return false;
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
      if (this.gezogen != null) {
         this.gezogen.x = (float)event.x() - this.griffX;
         this.gezogen.y = (float)Math.max(32.0, Math.min(this.height - 24.0, event.y() - this.griffY));
         this.gezogen.x = Math.max(-120.0F, Math.min((float)(this.width - 30), this.gezogen.x));
         return true;
      } else if (this.regler != null) {
         this.reglerSetzen(event.x());
         return true;
      } else {
         return super.mouseDragged(event, dragX, dragY);
      }
   }

   private void reglerSetzen(double mx) {
      if (this.regler != null && !(this.reglerBreite <= 0.0F)) {
         this.regler.setRatio((mx - this.reglerX) / this.reglerBreite);
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      if (this.gezogen == null && this.regler == null) {
         return super.mouseReleased(event);
      } else {
         this.gezogen = null;
         this.regler = null;
         this.speichern();
         return true;
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      if (this.bereich == null) {
         return true;
      } else {
         for (Fenster fenster : Layout.imBereich(this.bereich)) {
            fenster.y += (float)scrollY * 18.0F;
         }

         return true;
      }
   }

   public boolean keyPressed(KeyEvent event) {
      int key = event.key();
      if (this.belegt != null) {
         this.belegt.setKey(key == Netz.TASTE_ESC ? -1 : key);
         this.belegt = null;
         this.speichern();
         return true;
      } else {
         if (this.sucheAktiv || !this.suche.isEmpty()) {
            if (key == Netz.TASTE_RUECK) {
               if (!this.suche.isEmpty()) {
                  this.suche = this.suche.substring(0, this.suche.length() - 1);
               }

               return true;
            }

            if (key == Netz.TASTE_ESC) {
               this.suche = "";
               this.sucheAktiv = false;
               return true;
            }
         }

         if (this.bereich != null && key == Netz.TASTE_ESC) {
            this.bereich = null;
            return true;
         } else if (this.bereich != null && key == Netz.TASTE_POS1) {
            Layout.zuruecksetzen();
            this.speichern();
            return true;
         } else {
            return super.keyPressed(event);
         }
      }
   }

   public boolean charTyped(CharacterEvent event) {
      if (this.belegt != null) {
         return true;
      } else if (this.bereich == null) {
         return super.charTyped(event);
      } else {
         String zeichen = event.codepointAsString();
         if (!zeichen.isEmpty() && this.suche.length() < 32) {
            this.suche = this.suche + zeichen;
            this.sucheAktiv = true;
            return true;
         } else {
            return super.charTyped(event);
         }
      }
   }

   private void speichern() {
      GlowCubeClient.config().save();
   }

   public void onClose() {
      this.speichern();
      super.onClose();
   }

   private static enum Art {
      TITEL,
      MODUL,
      SCHALTER,
      REGLER,
      AUSWAHL,
      LISTE,
      WAHL_HACKS,
      WAHL_KEIN,
      ZURUECK;
   }

   private record Treffer(float x, float y, float w, float h, Module module, Setting setting, Fenster fenster, ClickGuiScreen.Art art) {
   }
}
