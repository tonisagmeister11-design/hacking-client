package net.glowcube.client.util;

import net.glowcube.client.mixin.OptionInstanceAccessor;
import net.minecraft.client.Minecraft;

public final class Gamma {
   private static int holders;
   private static double original = -1.0;

   private Gamma() {
   }

   public static void acquire() {
      if (holders++ == 0) {
         Minecraft mc = Minecraft.getInstance();
         original = (Double)mc.options.gamma().get();
         setRaw(16.0);
      }
   }

   public static void release() {
      if (holders > 0 && --holders == 0 && original >= 0.0) {
         setRaw(original);
         original = -1.0;
      }
   }

   private static void setRaw(double value) {
      Minecraft mc = Minecraft.getInstance();
      ((OptionInstanceAccessor)(Object)mc.options.gamma()).glowcube$setValue(value);
   }
}
