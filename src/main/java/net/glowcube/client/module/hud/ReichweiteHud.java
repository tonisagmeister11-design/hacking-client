package net.glowcube.client.module.hud;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Optional;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.hud.TextHudModul;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ReichweiteHud extends TextHudModul {
   private final NumberSetting stellen = this.register(new NumberSetting("Nachkommastellen", "Wie genau die Reichweite angezeigt wird", 2.0, 0.0, 4.0, 1.0));
   private double letzte = -1.0;
   private long zeit;

   public ReichweiteHud() {
      super("Reichweite", "Zeigt die Reichweite deines letzten Schlags", Category.PVP_HUD);
   }

   @Override
   public boolean onEntityAttack(Entity ziel) {
      if (mc.player != null && ziel != null) {
         this.letzte = abstand(mc.player, ziel);
         this.zeit = System.currentTimeMillis();
      }

      return false;
   }

   private static double abstand(Entity angreifer, Entity ziel) {
      Vec3 auge = angreifer.getEyePosition(1.0F);
      Vec3 ende = auge.add(angreifer.getViewVector(1.0F).scale(6.0));
      AABB box = ziel.getBoundingBox();
      Optional<Vec3> treffer = box.clip(auge, ende);
      if (treffer.isPresent()) {
         return auge.distanceTo(treffer.get());
      } else {
         double x = Math.max(box.minX, Math.min(auge.x, box.maxX));
         double y = Math.max(box.minY, Math.min(auge.y, box.maxY));
         double z = Math.max(box.minZ, Math.min(auge.z, box.maxZ));
         return auge.distanceTo(new Vec3(x, y, z));
      }
   }

   @Override
   protected String text() {
      if (!(this.letzte < 0.0) && this.zeit + 2000L >= System.currentTimeMillis()) {
         StringBuilder muster = new StringBuilder("0");
         if (this.stellen.getInt() > 0) {
            muster.append('.').append("0".repeat(this.stellen.getInt()));
         }

         DecimalFormat format = new DecimalFormat(muster.toString(), DecimalFormatSymbols.getInstance(Locale.ROOT));
         format.setRoundingMode(RoundingMode.HALF_UP);
         return format.format(this.letzte) + " Bloecke";
      } else {
         this.letzte = -1.0;
         return "0 Bloecke";
      }
   }
}
