package net.glowcube.client.module.misc;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.gui.ClickGuiScreen;
import net.glowcube.client.render.Netz;

public final class ClickGuiModule extends Module {
   public ClickGuiModule() {
      super("ClickGUI", "Das Fenster hier", Category.MISC, 229);
   }

   @Override
   public void onEnable() {
      Netz.bildschirmSetzen(new ClickGuiScreen());
      this.setEnabledSilently(false);
   }
}
