package net.glowcube.client.module.hud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.hud.TextHudModul;

public final class UhrzeitHud extends TextHudModul {
   private static final DateTimeFormatter MIT_SEKUNDEN = DateTimeFormatter.ofPattern("HH:mm:ss");
   private static final DateTimeFormatter OHNE_SEKUNDEN = DateTimeFormatter.ofPattern("HH:mm");
   private final BooleanSetting sekunden = this.register(new BooleanSetting("Sekunden", "Sekunden mit anzeigen", true));

   public UhrzeitHud() {
      super("Uhrzeit", "Zeigt die echte Uhrzeit");
   }

   @Override
   protected String text() {
      return LocalTime.now().format(this.sekunden.get() ? MIT_SEKUNDEN : OHNE_SEKUNDEN);
   }
}
