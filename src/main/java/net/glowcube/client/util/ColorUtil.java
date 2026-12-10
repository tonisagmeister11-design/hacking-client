package net.glowcube.client.util;

public final class ColorUtil {
   private ColorUtil() {
   }

   public static int argb(int a, int r, int g, int b) {
      return (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | b & 0xFF;
   }

   public static int alpha(int color) {
      return color >>> 24 & 0xFF;
   }

   public static int red(int color) {
      return color >> 16 & 0xFF;
   }

   public static int green(int color) {
      return color >> 8 & 0xFF;
   }

   public static int blue(int color) {
      return color & 0xFF;
   }

   public static int withAlpha(int color, float alpha) {
      int a = (int)(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
      return a << 24 | color & 16777215;
   }

   public static int fade(int color, float factor) {
      return withAlpha(color, alpha(color) / 255.0F * factor);
   }

   public static int lerp(int from, int to, float t) {
      float f = Math.max(0.0F, Math.min(1.0F, t));
      return argb(
         Math.round(alpha(from) + (alpha(to) - alpha(from)) * f),
         Math.round(red(from) + (red(to) - red(from)) * f),
         Math.round(green(from) + (green(to) - green(from)) * f),
         Math.round(blue(from) + (blue(to) - blue(from)) * f)
      );
   }

   public static int gradient(int a, int b, int c, float t) {
      float p = t % 1.0F;
      if (p < 0.33333334F) {
         return lerp(a, b, p * 3.0F);
      } else {
         return p < 0.6666667F ? lerp(b, c, (p - 0.33333334F) * 3.0F) : lerp(c, a, (p - 0.6666667F) * 3.0F);
      }
   }

   public static int shade(int color, float factor) {
      return argb(
         alpha(color),
         Math.min(255, Math.round(red(color) * factor)),
         Math.min(255, Math.round(green(color) * factor)),
         Math.min(255, Math.round(blue(color) * factor))
      );
   }
}
