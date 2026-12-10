package net.glowcube.client.module.player;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.mixin.MinecraftAccessor;
import net.minecraft.world.item.BlockItem;

public final class FastPlace extends Module {
   private final NumberSetting pause = this.register(new NumberSetting("Pause", "Ticks zwischen zwei Rechtsklicks (Vanilla 4)", 0.0, 0.0, 3.0, 1.0));
   private final BooleanSetting nurBloecke = this.register(new BooleanSetting("Nur Bloecke", "Nur wenn ein Block in der Hand liegt", false));

   public FastPlace() {
      super("FastPlace", "Rechtsklick ohne Pause - schneller bauen", Category.PLAYER);
   }

   @Override
   public void onTick() {
      if (!this.nurBloecke.get()
         || this.player().getMainHandItem().getItem() instanceof BlockItem
         || this.player().getOffhandItem().getItem() instanceof BlockItem) {
         MinecraftAccessor zugang = (MinecraftAccessor)mc;
         if (zugang.glowcube$rechtsklickPause() > this.pause.getInt()) {
            zugang.glowcube$setzeRechtsklickPause(this.pause.getInt());
         }
      }
   }
}
