package net.glowcube.client.util;

public final class Theme {
   public static final int BACKDROP = -939063280;
   public static final int PANEL = -233959400;
   public static final int PANEL_LIGHT = -15394522;
   public static final int RAIL = -16052972;
   public static final int CARD = -15460314;
   public static final int CARD_HOVER = -14999245;
   public static final int OUTLINE = 654311423;
   public static final int OUTLINE_SOFT = 352321535;
   public static final int TEXT = -854529;
   public static final int TEXT_DIM = -7695444;
   public static final int TEXT_FAINT = -11116939;
   public static final int ACCENT_A = -12848940;
   public static final int ACCENT_B = -6591489;
   public static final int ACCENT_C = -41054;
   private static final long CYCLE_NANOS = 8000000000L;

   private Theme() {
   }

   public static float phase() {
      return (float)Math.floorMod(System.nanoTime(), 8000000000L) / 8.0E9F;
   }

   public static int accentStart() {
      return ColorUtil.gradient(-12848940, -6591489, -41054, phase());
   }

   public static int accentEnd() {
      return ColorUtil.gradient(-12848940, -6591489, -41054, (phase() + 0.25F) % 1.0F);
   }

   public static int accentAt(float offset) {
      return ColorUtil.gradient(-12848940, -6591489, -41054, (phase() + offset) % 1.0F);
   }
}
