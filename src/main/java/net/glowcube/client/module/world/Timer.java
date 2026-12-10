package net.glowcube.client.module.world;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.NumberSetting;

public final class Timer extends Module {
   private static Timer instance;
   private final NumberSetting speed = this.register(new NumberSetting("Speed", "Wie schnell die Welt tickt - 1 ist normal", 1.0, 0.1, 10.0, 0.1));

   public Timer() {
      super("Timer", "Beschleunigt die Weltuhr", Category.EXPLOIT);
      instance = this;
   }

   public static float factor() {
      return instance != null && instance.isEnabled() ? instance.speed.getFloat() : 1.0F;
   }

   @Override
   public String hudSuffix() {
      return this.speed.display() + "x";
   }
}
