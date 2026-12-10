package net.glowcube.client.module.performance;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.Leistung;

public final class UltraPerformance extends Module {
   private final NumberSetting sichtweite = this.register(
      new NumberSetting("Sichtweite", "Sichtweite in Chunks, solange der Modus laeuft (2 = am schnellsten)", 2.0, 2.0, 8.0, 1.0)
   );
   private final BooleanSetting pixel = this.register(
      new BooleanSetting("Pixel-Texturen", "Jeder Block wird ein Pixel (eigenes Ressourcenpaket, laedt kurz neu)", true)
   );

   public UltraPerformance() {
      super("Ultra-Performance", "Dreht fuer maximale FPS alles herunter und stellt es beim Ausschalten zurueck", Category.PERFORMANCE);
   }

   @Override
   public void onEnable() {
      if (mc.options != null) {
         Leistung.an(this.sichtweite.getInt(), this.pixel.get());
      }
   }

   @Override
   public void onDisable() {
      Leistung.aus();
   }
}
