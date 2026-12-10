package net.glowcube.client.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.gui.ClickGuiScreen;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.ColorUtil;
import net.glowcube.client.util.Render2D;
import net.glowcube.client.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

public final class HudRenderer {
   private static final int MARGIN = 6;

   public void render(GuiGraphicsExtractor gfx) {
      Minecraft mc = Minecraft.getInstance();
      KlickZaehler.aktualisieren();
      if (mc.player != null) {
         if (!(Netz.bildschirm() instanceof ClickGuiScreen)) {
            this.drawWatermark(gfx);
            int breite = mc.getWindow().getGuiScaledWidth();
            float listeEnde = this.drawModuleList(gfx, breite);
            HudAnzeigen.zeichnen(zeichner(gfx), breite, mc.getWindow().getGuiScaledHeight(), 26.0F, listeEnde + 3.0F);
         }
      }
   }

   private void drawWatermark(GuiGraphicsExtractor gfx) {
      String name = "GLOWCUBE";
      String tag = GlowCubeClient.target();
      float w = Render2D.width(name) + Render2D.width(tag) + 22;
      float h = 16.0F;
      Render2D.roundedRect(gfx, 6.0F, 6.0F, w, h, 8.0F, -1341123552);
      Render2D.roundedGradientH(gfx, 11.0F, 11.0F, 2.0F, 6.0F, 1.0F, Theme.accentStart(), Theme.accentEnd());
      Render2D.textGradient(gfx, name, 17.0F, 10.0F, Theme.accentStart(), Theme.accentEnd());
      Render2D.text(gfx, tag, 17 + Render2D.width(name) + 6, 10.0F, -11116939);
   }

   private float drawModuleList(GuiGraphicsExtractor gfx, int screenWidth) {
      List<Module> active = new ArrayList<>();

      for (Module module : GlowCubeClient.modules().all()) {
         if (module.isEnabled() && module.category() != Category.MISC && !(module instanceof HudModul)) {
            active.add(module);
         }
      }

      active.sort(Comparator.<Module>comparingInt(modulex -> Render2D.width(this.label(modulex))).reversed());
      float y = 6.0F;
      int index = 0;

      for (Module modulex : active) {
         String text = this.label(modulex);
         float textWidth = Render2D.width(text);
         float x = screenWidth - 6 - textWidth - 8.0F;
         int accent = Theme.accentAt(index * 0.06F);
         Render2D.rect(gfx, x - 4.0F, y, textWidth + 12.0F, 12.0F, -1726999520);
         Render2D.rect(gfx, screenWidth - 6, y, 2.0F, 12.0F, accent);
         Render2D.text(gfx, modulex.name(), x, y + 2.0F, -854529);
         String suffix = modulex.hudSuffix();
         if (suffix != null) {
            Render2D.text(gfx, suffix, x + Render2D.width(modulex.name()) + 4.0F, y + 2.0F, ColorUtil.fade(accent, 0.9F));
         }

         y += 13.0F;
         index++;
      }

      return y;
   }

   private static HudZeichner zeichner(final GuiGraphicsExtractor gfx) {
      return new HudZeichner() {
         @Override
         public void rect(float x, float y, float w, float h, int farbe) {
            Render2D.rect(gfx, x, y, w, h, farbe);
         }

         @Override
         public void rundRect(float x, float y, float w, float h, float radius, int farbe) {
            Render2D.roundedRect(gfx, x, y, w, h, radius, farbe);
         }

         @Override
         public void text(String text, float x, float y, int farbe, boolean schatten) {
            if (schatten) {
               Render2D.textShadow(gfx, text, x, y, farbe);
            } else {
               Render2D.text(gfx, text, x, y, farbe);
            }
         }

         @Override
         public int breite(String text) {
            return Render2D.width(text);
         }

         @Override
         public void gegenstand(ItemStack stack, int x, int y) {
            gfx.item(stack, x, y);
            gfx.itemDecorations(Minecraft.getInstance().font, stack, x, y, null);
         }
      };
   }

   private String label(Module module) {
      String suffix = module.hudSuffix();
      return suffix == null ? module.name() : module.name() + " " + suffix;
   }
}
