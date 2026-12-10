package net.glowcube.client.matrix;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLMouse;

/**
 * Die Matrix: Die Welt steht still, man sieht sie von oben als Karte und kann mit dem
 * Schwert-Zeiger alles veraendern. Jede Aktion fuehrt der Server aus (der prueft die Admin-Rechte).
 */
public final class MatrixScreen extends Screen {
   private static final int GRUEN = 0xFF33FF66;
   private static final int GRUEN_DUNKEL = 0xFF0B5A23;
   private static final int OBEN = 24;
   private static final int UNTEN = 34;
   private static final int LISTE_B = 128;
   private static final String[] DIMENSIONEN = {"minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"};
   private static final String[] PALETTE = {
      "minecraft:stone", "minecraft:grass_block", "minecraft:glass", "minecraft:obsidian", "minecraft:water",
      "minecraft:lava", "minecraft:gold_block", "minecraft:diamond_block", "minecraft:tnt", "minecraft:oak_planks"
   };

   private record Werkzeug(byte id, String name, String hilfe, ItemStack symbol) {
   }

   private static final Werkzeug[] WERKZEUGE = {
      new Werkzeug(MatrixProtokoll.W_SCHWERT, "Schwert", "Schlaegt zu - Shift-Klick toetet sofort", new ItemStack(Items.NETHERITE_SWORD)),
      new Werkzeug(MatrixProtokoll.W_BLOCK, "Block", "Setzt eine Schicht Bloecke (B = Block waehlen)", new ItemStack(Items.STONE)),
      new Werkzeug(MatrixProtokoll.W_TNT, "TNT", "Zuendet eine Explosion (Staerke = Wucht)", new ItemStack(Items.TNT)),
      new Werkzeug(MatrixProtokoll.W_ABTRAGEN, "Abtragen", "Entfernt den ganzen Berg im Radius", new ItemStack(Items.NETHERITE_PICKAXE)),
      new Werkzeug(MatrixProtokoll.W_ANHEBEN, "Anheben", "Hebt Bloecke in die Luft", new ItemStack(Items.PISTON)),
      new Werkzeug(MatrixProtokoll.W_BLITZ, "Blitz", "Laesst einen Blitz einschlagen", new ItemStack(Items.BLAZE_ROD)),
      new Werkzeug(MatrixProtokoll.W_TELEPORT, "Teleport", "Teleportiert dich an die Stelle", new ItemStack(Items.ENDER_PEARL)),
      new Werkzeug(MatrixProtokoll.W_HOLEN, "Holen", "Holt einen Spieler zu dir", new ItemStack(Items.LEAD))
   };

   private record Blitzer(double x, double y, long zeit) {
   }

   private final Runnable beimSchliessen;
   private final List<Blitzer> blitzer = new ArrayList<>();
   private final List<long[]> nachladen = new ArrayList<>();
   private final int[] regenKopf = new int[400];
   private final Random zufall = new Random();
   private String dim;
   private double mitteX;
   private double mitteZ;
   private float massstab = 2.0F;
   private int werkzeug;
   private int radius = 4;
   private float staerke = 6.0F;
   private int palette;
   private String block = "minecraft:stone";
   private boolean geoeffnet;
   private boolean ziehen;
   private double zugX;
   private double zugY;
   private long spielerAbfrage;
   private boolean zeigerVersteckt;
   private String hoverSpieler;

   public MatrixScreen(Runnable beimSchliessen) {
      super(Component.literal("Matrix"));
      this.beimSchliessen = beimSchliessen;
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         this.dim = mc.player.level().dimension().identifier().toString();
         this.mitteX = mc.player.getX();
         this.mitteZ = mc.player.getZ();
         if (mc.player.getMainHandItem().getItem() instanceof BlockItem bi) {
            this.block = BuiltInRegistries.BLOCK.getKey(bi.getBlock()).toString();
         }
      } else {
         this.dim = DIMENSIONEN[0];
      }
      for (int i = 0; i < this.regenKopf.length; i++) {
         this.regenKopf[i] = this.zufall.nextInt(2000);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   // ------------------------------------------------------------ Ablauf

   @Override
   public void tick() {
      MatrixClient.Status s = MatrixClient.status();
      if (s == MatrixClient.Status.ERLAUBT && !this.geoeffnet) {
         this.geoeffnet = true;
         MatrixClient.senden(new MatrixProtokoll.Schreiber(MatrixProtokoll.C_OEFFNEN).bool(true).fertig());
      }
      if (this.geoeffnet && System.currentTimeMillis() - this.spielerAbfrage > 1000L) {
         this.spielerAbfrage = System.currentTimeMillis();
         MatrixClient.senden(new MatrixProtokoll.Schreiber(MatrixProtokoll.C_SPIELER).fertig());
      }
      long jetzt = System.currentTimeMillis();
      for (Iterator<long[]> it = this.nachladen.iterator(); it.hasNext(); ) {
         long[] n = it.next();
         if (jetzt >= n[0]) {
            MatrixClient.veraltet(this.dim, n[1], n[2], (int)n[3]);
            it.remove();
         }
      }
   }

   @Override
   public void removed() {
      this.zeigerZeigen();
      if (this.geoeffnet) {
         MatrixClient.senden(new MatrixProtokoll.Schreiber(MatrixProtokoll.C_SCHLIESSEN).fertig());
         this.geoeffnet = false;
      }
      if (this.beimSchliessen != null) {
         this.beimSchliessen.run();
      }
      super.removed();
   }

   private void zeigerVerstecken(boolean verstecken) {
      if (verstecken == this.zeigerVersteckt) {
         return;
      }
      this.zeigerVersteckt = verstecken;
      if (verstecken) {
         SDLMouse.SDL_HideCursor();
      } else {
         SDLMouse.SDL_ShowCursor();
      }
   }

   private void zeigerZeigen() {
      if (this.zeigerVersteckt) {
         this.zeigerVerstecken(false);
      }
   }

   // ------------------------------------------------------------ Koordinaten

   private int kx0() {
      return 0;
   }

   private int kx1() {
      return this.width - LISTE_B;
   }

   private boolean inKarte(double mx, double my) {
      return mx >= this.kx0() && mx < this.kx1() && my >= OBEN && my < this.height - UNTEN;
   }

   private double weltX(double sx) {
      return this.mitteX + (sx - (this.kx0() + this.kx1()) / 2.0) / this.massstab;
   }

   private double weltZ(double sy) {
      return this.mitteZ + (sy - (OBEN + this.height - UNTEN) / 2.0) / this.massstab;
   }

   private double bildX(double wx) {
      return (this.kx0() + this.kx1()) / 2.0 + (wx - this.mitteX) * this.massstab;
   }

   private double bildY(double wz) {
      return (OBEN + this.height - UNTEN) / 2.0 + (wz - this.mitteZ) * this.massstab;
   }

   // ------------------------------------------------------------ Zeichnen

   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx) {
      this.extractRenderState(gfx, gfx.mouseX(), gfx.mouseY(), gfx.deltaTracker().getGameTimeDeltaPartialTick(false));
   }

   public void extractRenderState(GuiGraphicsExtractor gfx, int mx, int my, float pt) {
      Render2D.rect(gfx, 0, 0, this.width, this.height, 0xFF000000);
      this.regen(gfx);
      MatrixClient.Status s = MatrixClient.status();
      if (s != MatrixClient.Status.ERLAUBT) {
         String text = s == MatrixClient.Status.VERBOTEN ? "ZUGRIFF VERWEIGERT" : "Verbinde mit der Matrix ...";
         Render2D.rect(gfx, this.width / 2f - 150, this.height / 2f - 30, 300, 60, 0xE0000000);
         Render2D.textCentered(gfx, text, this.width / 2f, this.height / 2f - 18, s == MatrixClient.Status.VERBOTEN ? 0xFFFF4444 : GRUEN);
         Render2D.textCentered(gfx, MatrixClient.grund(), this.width / 2f, this.height / 2f - 4, 0xFFB0FFB0);
         Render2D.textCentered(gfx, "Esc schliesst", this.width / 2f, this.height / 2f + 12, 0xFF60A070);
         this.zeigerZeigen();
         return;
      }
      this.karte(gfx);
      this.spielerZeichnen(gfx, mx, my);
      this.vorschau(gfx, mx, my);
      this.blitzerZeichnen(gfx);
      this.kopf(gfx, mx, my);
      this.liste(gfx, mx, my);
      this.leiste(gfx, mx, my);
      this.meldungen(gfx);
      boolean drin = this.inKarte(mx, my);
      this.zeigerVerstecken(drin);
      if (drin) {
         this.schwertZeiger(gfx, mx, my);
      }
   }

   private void regen(GuiGraphicsExtractor gfx) {
      long t = System.currentTimeMillis() / 45L;
      int spalten = Math.min(this.regenKopf.length, this.width / 10 + 1);
      for (int c = 0; c < spalten; c++) {
         int kopf = (int)((t + this.regenKopf[c]) % (this.height / 9 + 30));
         for (int k = 0; k < 14; k++) {
            int zeile = kopf - k;
            if (zeile < 0 || zeile * 9 > this.height) {
               continue;
            }
            int hell = k == 0 ? 0xFFC8FFD2 : (0xFF << 24) | (Math.max(20, 200 - k * 14) << 8) | 0x10;
            int a = (k == 0 ? 255 : Math.max(30, 220 - k * 15));
            hell = (a << 24) | (hell & 0xFFFFFF);
            char z = (char)('0' + (int)((c * 31L + zeile * 17L + t / 6) % 43));
            Render2D.text(gfx, String.valueOf(z), c * 10, zeile * 9, hell);
         }
      }
   }

   private void karte(GuiGraphicsExtractor gfx) {
      int x0 = this.kx0();
      int x1 = this.kx1();
      int y0 = OBEN;
      int y1 = this.height - UNTEN;
      Render2D.rect(gfx, x0, y0, x1 - x0, 1, GRUEN_DUNKEL);
      int zelle = Math.max(1, Math.round(this.massstab));
      int schritt = 1;
      if (this.massstab < 2.0F) {
         schritt = (int)Math.ceil(2.0 / this.massstab);
         zelle = Math.max(1, Math.round(schritt * this.massstab));
      }
      List<int[]> fehlend = new ArrayList<>();
      double startWX = Math.floor(this.weltX(x0) / schritt) * schritt;
      double startWZ = Math.floor(this.weltZ(y0) / schritt) * schritt;
      for (double wz = startWZ; ; wz += schritt) {
         int sy = (int)Math.floor(this.bildY(wz));
         if (sy >= y1) {
            break;
         }
         int sy2 = Math.min(y1, (int)Math.floor(this.bildY(wz + schritt)));
         int lauf = 0;
         int laufStart = 0;
         int laufEnde = 0;
         for (double wx = startWX; ; wx += schritt) {
            int sx = (int)Math.floor(this.bildX(wx));
            if (sx >= x1) {
               break;
            }
            int sx2 = Math.min(x1, (int)Math.floor(this.bildX(wx + schritt)));
            int bx = (int)wx;
            int bz = (int)wz;
            int cx = bx >> 4;
            int cz = bz >> 4;
            MatrixClient.Kachel k = MatrixClient.kachel(this.dim, cx, cz);
            int farbe = 0;
            if (k == null || k.veraltet) {
               if (fehlend.size() < 64 && ((bx & 15) < schritt) && ((bz & 15) < schritt)) {
                  fehlend.add(new int[]{cx, cz});
               }
            }
            if (k != null && k.vorhanden) {
               int i = (bz & 15) * 16 + (bx & 15);
               int f = k.farbe[i];
               if (f != 0) {
                  int h = k.hoehe[i];
                  int nord = h;
                  MatrixClient.Kachel kn = (bz & 15) == 0 ? MatrixClient.kachel(this.dim, cx, cz - 1) : k;
                  if (kn != null && kn.vorhanden) {
                     nord = kn.hoehe[((bz - 1) & 15) * 16 + (bx & 15)];
                  }
                  int faktor = h > nord ? 255 : h < nord ? 180 : 220;
                  farbe = 0xFF000000 | ((f >> 16 & 255) * faktor / 255) << 16 | ((f >> 8 & 255) * faktor / 255) << 8 | (f & 255) * faktor / 255;
               }
            }
            sx = Math.max(sx, x0);
            sx2 = Math.max(sx2, sx + 1);
            if (farbe == lauf && laufEnde == sx) {
               laufEnde = sx2;
            } else {
               if (lauf != 0) {
                  Render2D.rect(gfx, laufStart, Math.max(sy, y0), laufEnde - laufStart, sy2 - Math.max(sy, y0), lauf);
               }
               lauf = farbe;
               laufStart = sx;
               laufEnde = sx2;
            }
         }
         if (lauf != 0) {
            Render2D.rect(gfx, laufStart, Math.max(sy, y0), laufEnde - laufStart, sy2 - Math.max(sy, y0), lauf);
         }
      }
      // Kacheln nachfragen: die naechsten zur Mitte zuerst, hoechstens 16 pro Paket.
      if (!fehlend.isEmpty()) {
         int mcx = (int)Math.floor(this.mitteX) >> 4;
         int mcz = (int)Math.floor(this.mitteZ) >> 4;
         fehlend.sort((a, b) -> Integer.compare(Math.abs(a[0] - mcx) + Math.abs(a[1] - mcz), Math.abs(b[0] - mcx) + Math.abs(b[1] - mcz)));
         List<int[]> senden = new ArrayList<>();
         for (int[] c : fehlend) {
            if (senden.size() >= MatrixProtokoll.MAX_CHUNKS_PRO_ANFRAGE) {
               break;
            }
            if (MatrixClient.anfragenErlaubt(this.dim, c[0], c[1])) {
               senden.add(c);
            }
         }
         if (!senden.isEmpty()) {
            MatrixProtokoll.Schreiber out = new MatrixProtokoll.Schreiber(MatrixProtokoll.C_KARTE).t(this.dim).i(senden.size());
            for (int[] c : senden) {
               out.i(c[0]).i(c[1]);
            }
            MatrixClient.senden(out.fertig());
         }
      }
   }

   private void spielerZeichnen(GuiGraphicsExtractor gfx, int mx, int my) {
      this.hoverSpieler = null;
      Minecraft mc = Minecraft.getInstance();
      for (MatrixClient.Spieler p : MatrixClient.spieler()) {
         if (!p.dim().equals(this.dim)) {
            continue;
         }
         int sx = (int)this.bildX(p.x());
         int sy = (int)this.bildY(p.z());
         if (!this.inKarte(sx, sy)) {
            continue;
         }
         boolean ich = mc.player != null && p.id().equals(mc.player.getUUID());
         boolean hover = Math.abs(mx - sx) <= 6 && Math.abs(my - sy) <= 6;
         if (hover && !ich) {
            this.hoverSpieler = p.id().toString();
         }
         int farbe = ich ? 0xFF55FFFF : hover ? 0xFFFF5555 : 0xFFFFFFFF;
         Render2D.rect(gfx, sx - 4, sy - 4, 8, 8, 0xFF000000);
         Render2D.rect(gfx, sx - 3, sy - 3, 6, 6, farbe);
         String name = p.name() + " (" + (int)p.y() + ")";
         Render2D.textShadow(gfx, name, sx - Render2D.width(name) / 2f, sy - 15, farbe);
         float anteil = p.maxLeben() > 0 ? Math.max(0, Math.min(1, p.leben() / p.maxLeben())) : 0;
         Render2D.rect(gfx, sx - 10, sy + 6, 20, 3, 0xFF400000);
         Render2D.rect(gfx, sx - 10, sy + 6, 20 * anteil, 3, 0xFFFF3030);
      }
   }

   private boolean flaechenWerkzeug() {
      byte w = WERKZEUGE[this.werkzeug].id();
      return w == MatrixProtokoll.W_BLOCK || w == MatrixProtokoll.W_ABTRAGEN || w == MatrixProtokoll.W_ANHEBEN;
   }

   private int wirkRadius() {
      return WERKZEUGE[this.werkzeug].id() == MatrixProtokoll.W_ANHEBEN ? Math.min(this.radius, MatrixProtokoll.MAX_RADIUS_ANHEBEN) : this.radius;
   }

   private void vorschau(GuiGraphicsExtractor gfx, int mx, int my) {
      if (!this.inKarte(mx, my) || !this.flaechenWerkzeug()) {
         return;
      }
      float r = this.wirkRadius() * this.massstab;
      int n = 40;
      for (int i = 0; i < n; i++) {
         double w = Math.PI * 2 * i / n;
         Render2D.rect(gfx, (float)(mx + Math.cos(w) * r) - 1, (float)(my + Math.sin(w) * r) - 1, 2, 2, 0xC033FF66);
      }
   }

   private void schwertZeiger(GuiGraphicsExtractor gfx, int mx, int my) {
      ItemStack symbol = WERKZEUGE[this.werkzeug].symbol();
      if (WERKZEUGE[this.werkzeug].id() == MatrixProtokoll.W_BLOCK) {
         symbol = this.blockSymbol();
      }
      // Der Zeiger ist das Werkzeug - beim Schwert zeigt die Klinge auf die Stelle.
      gfx.pose().pushMatrix();
      gfx.pose().translate(mx - 2, my - 22);
      gfx.pose().scale(1.5F, 1.5F);
      gfx.item(symbol, 0, 0);
      gfx.pose().popMatrix();
   }

   private ItemStack blockSymbol() {
      var b = BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse(this.block));
      ItemStack s = new ItemStack(b.asItem());
      return s.isEmpty() ? new ItemStack(Items.BARRIER) : s;
   }

   private void blitzerZeichnen(GuiGraphicsExtractor gfx) {
      long jetzt = System.currentTimeMillis();
      for (Iterator<Blitzer> it = this.blitzer.iterator(); it.hasNext(); ) {
         Blitzer b = it.next();
         float t = (jetzt - b.zeit()) / 280.0F;
         if (t >= 1.0F) {
            it.remove();
            continue;
         }
         int a = (int)(255 * (1.0F - t));
         float groesse = 10 + t * 26;
         Render2D.rect(gfx, (float)b.x() - groesse / 2, (float)b.y() - 1, groesse, 2, a << 24 | 0xFFFFFF);
         Render2D.rect(gfx, (float)b.x() - 1, (float)b.y() - groesse / 2, 2, groesse, a << 24 | 0xFFFFFF);
         // Das Schwert erscheint kurz und schwingt ueber die Stelle.
         gfx.pose().pushMatrix();
         gfx.pose().translate((float)b.x(), (float)b.y());
         gfx.pose().rotate((float)Math.toRadians(-60 + 150 * t));
         gfx.pose().scale(3.0F, 3.0F);
         gfx.pose().translate(-2, -14);
         gfx.item(WERKZEUGE[0].symbol(), 0, 0);
         gfx.pose().popMatrix();
      }
   }

   private void kopf(GuiGraphicsExtractor gfx, int mx, int my) {
      Render2D.rect(gfx, 0, 0, this.width, OBEN, 0xF0000000);
      Render2D.textShadow(gfx, "M A T R I X", 6, 8, GRUEN);
      String zustand = MatrixClient.eingefroren() ? "WELT EINGEFROREN" : "Welt laeuft";
      int x = 6 + Render2D.width("M A T R I X") + 14;
      Render2D.textShadow(gfx, zustand, x, 8, MatrixClient.eingefroren() ? 0xFF66CCFF : 0xFFFFAA33);
      x += Render2D.width(zustand) + 14;
      String d = this.dim.replace("minecraft:", "");
      String pos = this.inKarte(mx, my) ? "  " + (int)Math.floor(this.weltX(mx)) + " / " + (int)Math.floor(this.weltZ(my)) : "";
      String info = d + pos + "   1:" + String.format(java.util.Locale.ROOT, "%.2f", 1 / this.massstab);
      Render2D.textShadow(gfx, info, x, 8, 0xFFB0FFB0);
      x += Render2D.width(info) + 14;
      String[] hilfen = {"F Frieren  D Dimension  C Mitte  B Block  [ ] Radius  - + Staerke  Esc", "F  D  C  B  [ ]  - +  Esc"};
      for (String hilfe : hilfen) {
         if (this.width - Render2D.width(hilfe) - 6 >= x) {
            Render2D.text(gfx, hilfe, this.width - Render2D.width(hilfe) - 6, 8, 0xFF5FA070);
            break;
         }
      }
   }

   private void liste(GuiGraphicsExtractor gfx, int mx, int my) {
      int x = this.width - LISTE_B;
      Render2D.rect(gfx, x, OBEN, LISTE_B, this.height - OBEN - UNTEN, 0xE0000000);
      Render2D.rect(gfx, x, OBEN, 1, this.height - OBEN - UNTEN, GRUEN_DUNKEL);
      List<MatrixClient.Spieler> alle = MatrixClient.spieler();
      Render2D.textShadow(gfx, "Online: " + alle.size(), x + 6, OBEN + 5, GRUEN);
      int y = OBEN + 18;
      for (MatrixClient.Spieler p : alle) {
         if (y > this.height - UNTEN - 20) {
            break;
         }
         boolean hover = mx >= x && my >= y && my < y + 20;
         if (hover) {
            Render2D.rect(gfx, x + 2, y, LISTE_B - 4, 20, 0x4033FF66);
         }
         Render2D.text(gfx, Render2D.clip(p.name(), LISTE_B - 12), x + 6, y + 1, 0xFFFFFFFF);
         String wo = p.dim().replace("minecraft:", "").replace("the_", "") + " " + (int)p.x() + " " + (int)p.y() + " " + (int)p.z();
         Render2D.text(gfx, Render2D.clip(wo, LISTE_B - 12), x + 6, y + 10, 0xFF70B080);
         y += 22;
      }
   }

   private void leiste(GuiGraphicsExtractor gfx, int mx, int my) {
      int y = this.height - UNTEN;
      Render2D.rect(gfx, 0, y, this.width, UNTEN, 0xF0000000);
      Render2D.rect(gfx, 0, y, this.width, 1, GRUEN_DUNKEL);
      for (int i = 0; i < WERKZEUGE.length; i++) {
         int x = 6 + i * 26;
         boolean an = i == this.werkzeug;
         Render2D.rect(gfx, x, y + 5, 22, 22, an ? 0xFF1E7A3A : Render2D.hovered(mx, my, x, y + 5, 22, 22) ? 0xFF1A3322 : 0xFF0D1A11);
         gfx.item(i == 1 ? this.blockSymbol() : WERKZEUGE[i].symbol(), x + 3, y + 8);
         Render2D.text(gfx, String.valueOf(i + 1), x + 1, y + 5, 0xFF9FFFB0);
      }
      Werkzeug w = WERKZEUGE[this.werkzeug];
      int tx = 6 + WERKZEUGE.length * 26 + 6;
      Render2D.textShadow(gfx, w.name() + ": " + w.hilfe(), tx, y + 6, GRUEN);
      String werte = "Radius " + this.wirkRadius() + "   Staerke " + (int)this.staerke + "   Block " + this.block.replace("minecraft:", "");
      Render2D.text(gfx, werte, tx, y + 19, 0xFFB0FFB0);
   }

   private void meldungen(GuiGraphicsExtractor gfx) {
      int y = this.height - UNTEN - 12;
      List<MatrixClient.Meldung> m = MatrixClient.meldungen();
      for (int i = m.size() - 1; i >= 0; i--) {
         Render2D.textShadow(gfx, "> " + m.get(i).text(), 6, y, GRUEN);
         y -= 11;
      }
   }

   // ------------------------------------------------------------ Eingaben

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean doppelt) {
      double mx = e.x();
      double my = e.y();
      if (MatrixClient.status() != MatrixClient.Status.ERLAUBT) {
         return true;
      }
      if (e.button() == 1 || e.button() == 2) {
         this.ziehen = true;
         this.zugX = mx;
         this.zugY = my;
         return true;
      }
      int y = this.height - UNTEN;
      for (int i = 0; i < WERKZEUGE.length; i++) {
         if (Render2D.hovered(mx, my, 6 + i * 26, y + 5, 22, 22)) {
            this.werkzeug = i;
            return true;
         }
      }
      if (mx >= this.width - LISTE_B && my >= OBEN + 18) {
         int idx = (int)((my - OBEN - 18) / 22);
         List<MatrixClient.Spieler> alle = MatrixClient.spieler();
         if (idx >= 0 && idx < alle.size()) {
            MatrixClient.Spieler p = alle.get(idx);
            this.dim = p.dim();
            this.mitteX = p.x();
            this.mitteZ = p.z();
         }
         return true;
      }
      if (this.inKarte(mx, my)) {
         this.ausloesen(mx, my, e.hasShiftDown());
      }
      return true;
   }

   private void ausloesen(double mx, double my, boolean shift) {
      Werkzeug w = WERKZEUGE[this.werkzeug];
      String ziel = "";
      double x = this.weltX(mx);
      double z = this.weltZ(my);
      double y = 0;
      if (this.hoverSpieler != null) {
         for (MatrixClient.Spieler p : MatrixClient.spieler()) {
            if (p.id().toString().equals(this.hoverSpieler)) {
               ziel = this.hoverSpieler;
               x = p.x();
               y = p.y();
               z = p.z();
            }
         }
      }
      float st = this.staerke;
      if (w.id() == MatrixProtokoll.W_SCHWERT && shift) {
         st = 0.0F;
      }
      MatrixClient.senden(new MatrixProtokoll.Schreiber(MatrixProtokoll.C_AKTION).b(w.id()).t(this.dim).d(x).d(y).d(z).t(ziel)
         .i(this.wirkRadius()).f(st).t(this.block).fertig());
      if (w.id() == MatrixProtokoll.W_SCHWERT) {
         this.blitzer.add(new Blitzer(mx, my, System.currentTimeMillis()));
      }
      int r = Math.max(this.wirkRadius(), w.id() == MatrixProtokoll.W_TNT ? (int)this.staerke * 2 : 2);
      long jetzt = System.currentTimeMillis();
      this.nachladen.add(new long[]{jetzt + 300L, (long)x, (long)z, r});
      this.nachladen.add(new long[]{jetzt + 2500L, (long)x, (long)z, r});
      if (w.id() == MatrixProtokoll.W_TELEPORT) {
         this.mitteX = x;
         this.mitteZ = z;
      }
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
      if (this.ziehen) {
         this.mitteX -= (e.x() - this.zugX) / this.massstab;
         this.mitteZ -= (e.y() - this.zugY) / this.massstab;
         this.zugX = e.x();
         this.zugY = e.y();
         return true;
      }
      return false;
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent e) {
      this.ziehen = false;
      return true;
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      if (!this.inKarte(mx, my)) {
         return true;
      }
      double wx = this.weltX(mx);
      double wz = this.weltZ(my);
      this.massstab = (float)Math.max(0.125, Math.min(16.0, this.massstab * (sy > 0 ? 1.25 : 0.8)));
      // Zoom auf den Mauspunkt
      this.mitteX += wx - this.weltX(mx);
      this.mitteZ += wz - this.weltZ(my);
      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent e) {
      int k = e.key();
      if (k == Netz.TASTE_ESC) {
         this.onClose();
         return true;
      }
      if (MatrixClient.status() != MatrixClient.Status.ERLAUBT) {
         return true;
      }
      if (k >= InputConstants.KEY_1 && k <= InputConstants.KEY_8) {
         this.werkzeug = k - InputConstants.KEY_1;
      } else if (k == InputConstants.KEY_F) {
         MatrixClient.senden(new MatrixProtokoll.Schreiber(MatrixProtokoll.C_EINFRIEREN).bool(!MatrixClient.eingefroren()).fertig());
      } else if (k == InputConstants.KEY_D) {
         int i = 0;
         for (int j = 0; j < DIMENSIONEN.length; j++) {
            if (DIMENSIONEN[j].equals(this.dim)) {
               i = j + 1;
            }
         }
         this.dim = DIMENSIONEN[i % DIMENSIONEN.length];
         this.mitteX = 0;
         this.mitteZ = 0;
         for (MatrixClient.Spieler p : MatrixClient.spieler()) {
            if (p.dim().equals(this.dim)) {
               this.mitteX = p.x();
               this.mitteZ = p.z();
               break;
            }
         }
      } else if (k == InputConstants.KEY_C) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            this.dim = mc.player.level().dimension().identifier().toString();
            this.mitteX = mc.player.getX();
            this.mitteZ = mc.player.getZ();
         }
      } else if (k == InputConstants.KEY_B) {
         this.palette = (this.palette + 1) % PALETTE.length;
         this.block = PALETTE[this.palette];
         this.werkzeug = 1;
      } else if (k == InputConstants.KEY_LBRACKET) {
         this.radius = Math.max(0, this.radius - 1);
      } else if (k == InputConstants.KEY_RBRACKET) {
         this.radius = Math.min(MatrixProtokoll.MAX_RADIUS, this.radius + 1);
      } else if (k == InputConstants.KEY_MINUS || k == 86 /* Num - */) {
         this.staerke = Math.max(1, this.staerke - 1);
      } else if (k == InputConstants.KEY_EQUALS || k == InputConstants.KEY_ADD) {
         this.staerke = Math.min(40, this.staerke + 1);
      }
      return true;
   }

   // Fuer den Selbsttest
   public void testAusloesen(int werkzeugIndex, double wx, double wz, String zielUuid, int radius, float staerke) {
      this.werkzeug = werkzeugIndex;
      this.radius = radius;
      this.staerke = staerke;
      this.hoverSpieler = zielUuid;
      this.ausloesen(this.bildX(wx), this.bildY(wz), false);
   }

   public void testZentrieren(String dim, double x, double z, float massstab) {
      this.dim = dim;
      this.mitteX = x;
      this.mitteZ = z;
      this.massstab = massstab;
   }
}
