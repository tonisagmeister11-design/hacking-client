package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;

public final class NoSlow extends Module {
   private static NoSlow instanz;
   private final BooleanSetting items = this.register(new BooleanSetting("Beim Benutzen", "Volle Geschwindigkeit beim Essen, Trinken, Spannen, Blocken", true));

   public NoSlow() {
      super("NoSlow", "Kein Abbremsen beim Benutzen von Gegenstaenden", Category.MOVEMENT);
      instanz = this;
   }

   public static boolean beimBenutzen() {
      return instanz != null && instanz.isEnabled() && instanz.items.get();
   }
}
