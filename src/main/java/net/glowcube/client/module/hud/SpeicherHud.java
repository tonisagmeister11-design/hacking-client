package net.glowcube.client.module.hud;

import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.hud.TextHudModul;

public final class SpeicherHud extends TextHudModul {
   private final BooleanSetting prozent = this.register(new BooleanSetting("Prozent", "Den Anteil in Prozent dazuschreiben", true));

   public SpeicherHud() {
      super("Arbeitsspeicher", "Zeigt, wie viel Arbeitsspeicher Minecraft belegt");
   }

   @Override
   protected String text() {
      Runtime rt = Runtime.getRuntime();
      long belegt = (rt.totalMemory() - rt.freeMemory()) / 1024L / 1024L;
      long max = rt.maxMemory() / 1024L / 1024L;
      String text = belegt + "/" + max + " MB";
      return this.prozent.get() && max > 0L ? text + " (" + belegt * 100L / max + "%)" : text;
   }
}
