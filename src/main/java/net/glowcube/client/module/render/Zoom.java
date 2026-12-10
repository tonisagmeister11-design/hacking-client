package net.glowcube.client.module.render;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.mixin.OptionInstanceAccessor;

public final class Zoom extends Module {
   private final NumberSetting factor = this.register(new NumberSetting("Factor", "Wie stark herangeholt wird", 4.0, 1.5, 12.0, 0.5));
   private int original = -1;

   public Zoom() {
      super("Zoom", "Fernglas auf Tastendruck", Category.RENDER, 6);
   }

   @Override
   public void onEnable() {
      this.original = (Integer)mc.options.fov().get();
      ((OptionInstanceAccessor)(Object)mc.options.fov()).glowcube$setValue((int)Math.max(1L, Math.round(this.original / this.factor.get())));
   }

   @Override
   public void onDisable() {
      if (this.original > 0) {
         ((OptionInstanceAccessor)(Object)mc.options.fov()).glowcube$setValue(this.original);
         this.original = -1;
      }
   }

   @Override
   public String hudSuffix() {
      return this.factor.display() + "x";
   }
}
