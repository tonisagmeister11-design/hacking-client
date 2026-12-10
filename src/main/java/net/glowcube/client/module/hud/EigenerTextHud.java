package net.glowcube.client.module.hud;

import net.glowcube.client.core.setting.TextListSetting;
import net.glowcube.client.hud.TextHudModul;

public final class EigenerTextHud extends TextHudModul {
   private final TextListSetting text = this.register(new TextListSetting("Text", "Was angezeigt wird (der erste Eintrag)", "GlowCube"));

   public EigenerTextHud() {
      super("Eigener Text", "Zeigt einen Text, den du selbst festlegst");
   }

   @Override
   protected String text() {
      return this.text.size() == 0 ? "" : this.text.werte().get(0);
   }
}
