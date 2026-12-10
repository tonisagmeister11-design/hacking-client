package net.glowcube.client.module.render;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.render.WeltRender;
import net.minecraft.world.entity.Entity;

public final class Tracers extends Module {
   private final NumberSetting range = this.register(new NumberSetting("Range", "Umkreis in Bloecken", 96.0, 8.0, 256.0, 8.0));
   private final BooleanSetting players = this.register(new BooleanSetting("Players", "Spieler", true));
   private final BooleanSetting hostile = this.register(new BooleanSetting("Hostile", "Monster", false));
   private final BooleanSetting passive = this.register(new BooleanSetting("Passive", "Tiere", false));
   private final BooleanSetting items = this.register(new BooleanSetting("Items", "Liegende Gegenstaende", false));

   public Tracers() {
      super("Tracers", "Linien zu Entities", Category.RENDER);
   }

   @Override
   public void onWorldRender(WeltRender render) {
      if (this.inGame()) {
         double maxDistanceSq = this.range.get() * this.range.get();

         for (Entity entity : this.level().entitiesForRendering()) {
            if (entity != this.player() && !(entity.distanceToSqr(this.player()) > maxDistanceSq)) {
               int color = EntityGroups.colorFor(entity, this.players.get(), this.hostile.get(), this.passive.get(), this.items.get());
               if (color != 0) {
                  render.tracer(entity.getBoundingBox().getCenter(), color);
               }
            }
         }
      }
   }
}
