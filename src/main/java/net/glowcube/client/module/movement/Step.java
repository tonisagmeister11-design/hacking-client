package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.NumberSetting;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class Step extends Module {
   private static final double VANILLA = 0.6;
   private final NumberSetting height = this.register(new NumberSetting("Height", "Wie hoch ohne Sprung", 1.0, 0.6, 3.0, 0.1));

   public Step() {
      super("Step", "Stufen hochlaufen", Category.MOVEMENT, 25);
   }

   @Override
   public void onTick() {
      this.apply(this.height.get());
   }

   @Override
   public void onDisable() {
      if (this.inGame()) {
         this.apply(0.6);
      }
   }

   private void apply(double value) {
      AttributeInstance attribute = this.player().getAttribute(Attributes.STEP_HEIGHT);
      if (attribute != null && attribute.getBaseValue() != value) {
         attribute.setBaseValue(value);
      }
   }

   @Override
   public String hudSuffix() {
      return this.height.display();
   }
}
