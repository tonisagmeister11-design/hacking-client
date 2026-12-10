package net.glowcube.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Render2D {
   private Render2D() {
   }

   private static Font font() {
      return Minecraft.getInstance().font;
   }

   public static void rect(GuiGraphicsExtractor gfx, float x, float y, float w, float h, int color) {
      gfx.fill(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), color);
   }

   public static void gradientV(GuiGraphicsExtractor gfx, float x, float y, float w, float h, int top, int bottom) {
      gfx.fillGradient(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), top, bottom);
   }

   public static void roundedRect(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float radius, int color) {
      int xi = Math.round(x);
      int yi = Math.round(y);
      int wi = Math.round(w);
      int hi = Math.round(h);
      if (wi > 0 && hi > 0) {
         int r = Math.max(0, Math.min(Math.round(radius), Math.min(wi, hi) / 2));

         for (int i = 0; i < r; i++) {
            int inset = arcInset(r, i);
            gfx.fill(xi + inset, yi + i, xi + wi - inset, yi + i + 1, color);
            gfx.fill(xi + inset, yi + hi - i - 1, xi + wi - inset, yi + hi - i, color);
         }

         gfx.fill(xi, yi + r, xi + wi, yi + hi - r, color);
      }
   }

   public static void roundedGradientH(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float radius, int left, int right) {
      int xi = Math.round(x);
      int yi = Math.round(y);
      int wi = Math.round(w);
      int hi = Math.round(h);
      if (wi > 0 && hi > 0) {
         int r = Math.max(0, Math.min(Math.round(radius), Math.min(wi, hi) / 2));

         for (int col = 0; col < wi; col++) {
            int distance = Math.min(col, wi - col - 1);
            int inset = distance < r ? arcInset(r, distance) : 0;
            int color = ColorUtil.lerp(left, right, wi <= 1 ? 0.0F : (float)col / (wi - 1));
            gfx.fill(xi + col, yi + inset, xi + col + 1, yi + hi - inset, color);
         }
      }
   }

   private static int arcInset(int radius, int i) {
      double d = radius - i - 0.5;
      return (int)Math.round(radius - Math.sqrt(Math.max(0.0, radius * radius - d * d)));
   }

   public static void roundedOutline(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float radius, int color) {
      int xi = Math.round(x);
      int yi = Math.round(y);
      int wi = Math.round(w);
      int hi = Math.round(h);
      int r = Math.max(0, Math.min(Math.round(radius), Math.min(wi, hi) / 2));

      for (int i = 0; i < r; i++) {
         int inset = arcInset(r, i);
         int next = i + 1 < r ? arcInset(r, i + 1) : 0;
         int thickness = Math.max(1, inset - next);
         gfx.fill(xi + inset, yi + i, xi + inset + thickness, yi + i + 1, color);
         gfx.fill(xi + wi - inset - thickness, yi + i, xi + wi - inset, yi + i + 1, color);
         gfx.fill(xi + inset, yi + hi - i - 1, xi + inset + thickness, yi + hi - i, color);
         gfx.fill(xi + wi - inset - thickness, yi + hi - i - 1, xi + wi - inset, yi + hi - i, color);
      }

      gfx.fill(xi, yi + r, xi + 1, yi + hi - r, color);
      gfx.fill(xi + wi - 1, yi + r, xi + wi, yi + hi - r, color);
      gfx.fill(xi + r, yi, xi + wi - r, yi + 1, color);
      gfx.fill(xi + r, yi + hi - 1, xi + wi - r, yi + hi, color);
   }

   public static void glow(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float radius, int color, int layers) {
      for (int i = layers; i >= 1; i--) {
         float spread = i * 1.5F;
         int faded = ColorUtil.withAlpha(color, 0.1F * (1.0F - (float)i / (layers + 1)));
         roundedRect(gfx, x - spread, y - spread, w + spread * 2.0F, h + spread * 2.0F, radius + spread, faded);
      }
   }

   public static void text(GuiGraphicsExtractor gfx, String text, float x, float y, int color) {
      gfx.text(font(), text, Math.round(x), Math.round(y), color, false);
   }

   public static void textShadow(GuiGraphicsExtractor gfx, String text, float x, float y, int color) {
      gfx.text(font(), text, Math.round(x), Math.round(y), color, true);
   }

   public static void textCentered(GuiGraphicsExtractor gfx, String text, float centerX, float y, int color) {
      text(gfx, text, centerX - width(text) / 2.0F, y, color);
   }

   public static void textGradient(GuiGraphicsExtractor gfx, String text, float x, float y, int from, int to) {
      float cursor = x;
      int length = text.length();

      for (int i = 0; i < length; i++) {
         String ch = String.valueOf(text.charAt(i));
         int color = ColorUtil.lerp(from, to, length <= 1 ? 0.0F : (float)i / (length - 1));
         text(gfx, ch, cursor, y, color);
         cursor += width(ch);
      }
   }

   public static int width(String text) {
      return font().width(text);
   }

   public static int lineHeight() {
      return 9;
   }

   public static String clip(String text, int maxWidth) {
      if (width(text) <= maxWidth) {
         return text;
      } else {
         StringBuilder builder = new StringBuilder();

         for (char c : text.toCharArray()) {
            if (width(builder.toString() + c + "...") > maxWidth) {
               break;
            }

            builder.append(c);
         }

         return builder + "...";
      }
   }

   public static void pushScissor(GuiGraphicsExtractor gfx, float x, float y, float w, float h) {
      gfx.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
   }

   public static void popScissor(GuiGraphicsExtractor gfx) {
      gfx.disableScissor();
   }

   public static boolean hovered(double mouseX, double mouseY, float x, float y, float w, float h) {
      return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
   }
}
