package net.glowcube.client.module.misc;

import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.render.Netz;
import net.minecraft.network.chat.Component;

public final class Panic extends Module {
   public Panic() {
      super("Panic", "Schaltet sofort alle aktivierten Features aus (auch /panic)", Category.MISC);
   }

   @Override
   public void onEnable() {
      this.setEnabledSilently(false);
      int aus = ausfuehren();
      Netz.nachricht(Component.literal("[GlowCube] Panic: " + aus + " Features ausgeschaltet."), false);
   }

   public static int ausfuehren() {
      int aus = 0;

      for (Module modul : GlowCubeClient.modules().all()) {
         if (!(modul instanceof Panic) && modul.isEnabled()) {
            try {
               modul.setEnabled(false);
            } catch (Throwable var5) {
               modul.setEnabledSilently(false);
            }

            aus++;
         }
      }

      try {
         GlowCubeClient.config().save();
      } catch (Throwable var4) {
      }

      return aus;
   }

   @Override
   public boolean bleibtNachWeltwechsel() {
      return false;
   }
}
