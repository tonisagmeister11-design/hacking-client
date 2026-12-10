package net.glowcube.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.glowcube.client.core.setting.BlockListSetting;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.Anim;
import net.glowcube.client.util.ColorUtil;
import net.glowcube.client.util.Render2D;
import net.glowcube.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class BlockListScreen extends Screen {
   private static final int PANEL_W = 300;
   private static final int PANEL_H = 260;
   private static final int ROW_H = 15;
   private static final int PAD = 12;
   private final Screen parent;
   private final BlockListSetting list;
   private final Anim opening = new Anim(0.0F, 14.0F);
   private String input = "";
   private float scroll;
   private float scrollTarget;
   private int panelX;
   private int panelY;

   public BlockListScreen(Screen parent, BlockListSetting list) {
      super(Component.literal("X-Ray Blocks"));
      this.parent = parent;
      this.list = list;
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      this.opening.snap(0.0F);
      this.opening.target(1.0F);
   }


   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx) {
      // Seit 26.4 uebergibt Minecraft nur noch den Extractor; Mausposition steckt darin.
      this.extractRenderState(gfx, gfx.mouseX(), gfx.mouseY(), gfx.deltaTracker().getGameTimeDeltaPartialTick(false));
   }

   public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
      float alpha = Anim.easeOut(this.opening.value());
      this.panelX = (this.width - 300) / 2;
      this.panelY = (this.height - 260) / 2;
      float y = this.panelY + (1.0F - alpha) * 12.0F;
      Render2D.rect(gfx, 0.0F, 0.0F, this.width, this.height, ColorUtil.fade(-939063280, alpha));
      Render2D.glow(gfx, this.panelX, y, 300.0F, 260.0F, 10.0F, ColorUtil.fade(Theme.accentStart(), alpha), 4);
      Render2D.roundedRect(gfx, this.panelX, y, 300.0F, 260.0F, 10.0F, ColorUtil.fade(-233959400, alpha));
      Render2D.roundedOutline(gfx, this.panelX, y, 300.0F, 260.0F, 10.0F, ColorUtil.fade(654311423, alpha));
      Render2D.textGradient(
         gfx,
         this.list.name().toUpperCase(Locale.ROOT),
         this.panelX + 12,
         y + 13.0F,
         ColorUtil.fade(Theme.accentStart(), alpha),
         ColorUtil.fade(Theme.accentEnd(), alpha)
      );
      String count = this.list.size() + " Eintraege";
      Render2D.text(gfx, count, this.panelX + 300 - 12 - Render2D.width(count), y + 13.0F, ColorUtil.fade(-11116939, alpha));
      float fieldY = y + 30.0F;
      Render2D.roundedRect(gfx, this.panelX + 12, fieldY, 276.0F, 18.0F, 9.0F, ColorUtil.fade(-16052972, alpha));
      Render2D.roundedOutline(gfx, this.panelX + 12, fieldY, 276.0F, 18.0F, 9.0F, ColorUtil.fade(this.input.isEmpty() ? 352321535 : Theme.accentStart(), alpha));
      String shown = this.input.isEmpty() ? "Block suchen, Enter fuegt hinzu" : this.input;
      Render2D.text(gfx, shown, this.panelX + 12 + 10, fieldY + 5.0F, ColorUtil.fade(this.input.isEmpty() ? -11116939 : -854529, alpha));
      float listY = fieldY + 26.0F;
      float listH = 260.0F - (listY - y) - 12.0F;
      List<String> entries = this.entries();
      float maxScroll = Math.max(0.0F, entries.size() * 15 - listH);
      this.scrollTarget = Math.max(0.0F, Math.min(maxScroll, this.scrollTarget));
      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * 0.35F;
      Render2D.pushScissor(gfx, this.panelX + 12, listY, 276.0F, listH);

      for (int i = 0; i < entries.size(); i++) {
         float rowY = listY + i * 15 - this.scroll;
         if (!(rowY + 15.0F < listY) && !(rowY > listY + listH)) {
            String id = entries.get(i);
            boolean present = this.list.contains(id);
            boolean hover = Render2D.hovered(mouseX, mouseY, this.panelX + 12, rowY, 276.0F, 15.0F);
            if (hover) {
               Render2D.roundedRect(gfx, this.panelX + 12, rowY, 276.0F, 15.0F, 4.0F, ColorUtil.fade(-14999245, alpha));
            }

            if (present) {
               Render2D.roundedGradientH(
                  gfx,
                  this.panelX + 12 + 2,
                  rowY + 4.0F,
                  2.0F,
                  7.0F,
                  1.0F,
                  ColorUtil.fade(Theme.accentStart(), alpha),
                  ColorUtil.fade(Theme.accentEnd(), alpha)
               );
            }

            Render2D.text(
               gfx, Render2D.clip(id.replace("minecraft:", ""), 236), this.panelX + 12 + 10, rowY + 4.0F, ColorUtil.fade(present ? -854529 : -11116939, alpha)
            );
            if (hover) {
               String action = present ? "−" : "+";
               Render2D.text(gfx, action, this.panelX + 300 - 12 - 14, rowY + 4.0F, ColorUtil.fade(present ? -41054 : -12848940, alpha));
            }
         }
      }

      Render2D.popScissor(gfx);
   }

   private List<String> entries() {
      if (this.input.isEmpty()) {
         return new ArrayList<>(this.list.ids());
      } else {
         String needle = this.input.toLowerCase(Locale.ROOT);
         List<String> found = new ArrayList<>();

         for (Identifier id : this.list.istWesen() ? BuiltInRegistries.ENTITY_TYPE.keySet() : BuiltInRegistries.BLOCK.keySet()) {
            String text = id.toString();
            if (text.contains(needle)) {
               found.add(text);
               if (found.size() >= 64) {
                  break;
               }
            }
         }

         return found;
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doppelklick) {
      double mouseX = event.x();
      double mouseY = event.y();
      float listY = this.panelY + 56;
      float listH = 192.0F;
      List<String> entries = this.entries();

      for (int i = 0; i < entries.size(); i++) {
         float rowY = listY + i * 15 - this.scroll;
         if (!(rowY < listY - 15.0F) && !(rowY > listY + listH) && Render2D.hovered(mouseX, mouseY, this.panelX + 12, rowY, 276.0F, 15.0F)) {
            String id = entries.get(i);
            if (this.list.contains(id)) {
               this.list.remove(id);
            } else {
               this.list.add(id);
            }

            return true;
         }
      }

      return super.mouseClicked(event, doppelklick);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      this.scrollTarget -= (float)scrollY * 24.0F;
      return true;
   }

   public boolean keyPressed(KeyEvent event) {
      int key = event.key();
      if (key == Netz.TASTE_RUECK) {
         if (!this.input.isEmpty()) {
            this.input = this.input.substring(0, this.input.length() - 1);
         }

         return true;
      } else if (key == Netz.TASTE_ENTER && !this.input.isEmpty()) {
         List<String> found = this.entries();
         if (!found.isEmpty()) {
            this.list.add(found.get(0));
            this.input = "";
         }

         return true;
      } else if (key == Netz.TASTE_ESC) {
         this.onClose();
         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   public boolean charTyped(CharacterEvent event) {
      int zeichen = event.codepoint();
      if (zeichen >= 32 && zeichen != 127) {
         this.input = this.input + event.codepointAsString();
         this.scrollTarget = 0.0F;
         return true;
      } else {
         return super.charTyped(event);
      }
   }

   public void onClose() {
      Netz.bildschirmSetzen(this.parent);
   }
}
