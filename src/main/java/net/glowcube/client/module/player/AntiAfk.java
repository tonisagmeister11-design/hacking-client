package net.glowcube.client.module.player;

import java.util.Random;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;

public final class AntiAfk extends Module {
   private final NumberSetting interval = this.register(new NumberSetting("Interval", "Sekunden zwischen zwei Regungen", 20.0, 5.0, 120.0, 5.0));
   private final BooleanSetting turn = this.register(new BooleanSetting("Turn", "Umsehen", true));
   private final BooleanSetting jump = this.register(new BooleanSetting("Jump", "Springen", false));
   private final Random random = new Random();
   private int ticks;

   public AntiAfk() {
      super("AntiAFK", "Haelt dich auf dem Server", Category.PLAYER, 16);
   }

   @Override
   public void onEnable() {
      this.ticks = 0;
   }

   @Override
   public void onTick() {
      if (++this.ticks >= this.interval.getInt() * 20) {
         this.ticks = 0;
         if (this.turn.get()) {
            this.player().setYRot(this.player().getYRot() + (this.random.nextFloat() - 0.5F) * 60.0F);
         }

         if (this.jump.get() && this.player().onGround()) {
            this.player().jumpFromGround();
         }
      }
   }
}
