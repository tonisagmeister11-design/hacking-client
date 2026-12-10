package net.glowcube.client.module.hud;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class SessionStatistik extends HudModul {
   private final BooleanSetting zuruecksetzen = this.register(
      new BooleanSetting("Zuruecksetzen", "Einschalten setzt alle Zahlen auf null (schaltet sich selbst wieder aus)", false)
   );
   private long start;
   private int bloecke;
   private int kills;
   private int tode;
   private double strecke;
   private Vec3 letzte;
   private BlockPos abbau;
   private boolean warTot;
   private final Map<Entity, Long> geschlagen = new HashMap<>();
   private final String[] zeilen = new String[5];

   public SessionStatistik() {
      super("Session-Statistik", "Spielzeit, Bloecke, Kills, Tode und Strecke dieser Sitzung", false, Category.HUD);
   }

   @Override
   public void onEnable() {
      this.nullen();
   }

   private void nullen() {
      this.start = System.currentTimeMillis();
      this.bloecke = 0;
      this.kills = 0;
      this.tode = 0;
      this.strecke = 0.0;
      this.letzte = null;
      this.abbau = null;
      this.geschlagen.clear();
   }

   @Override
   public boolean onBlockBreak(BlockPos pos) {
      this.abbau = pos;
      return false;
   }

   @Override
   public boolean onEntityAttack(Entity ziel) {
      this.geschlagen.put(ziel, System.currentTimeMillis());
      return false;
   }

   @Override
   public void onTick() {
      if (this.zuruecksetzen.get()) {
         this.nullen();
         this.zuruecksetzen.set(false);
      }

      if (this.abbau != null && this.level().getBlockState(this.abbau).isAir()) {
         this.bloecke++;
         this.abbau = null;
      }

      long jetzt = System.currentTimeMillis();
      Iterator<Entry<Entity, Long>> it = this.geschlagen.entrySet().iterator();

      while (it.hasNext()) {
         Entry<Entity, Long> e = it.next();
         if (e.getKey() instanceof LivingEntity lebend && lebend.isDeadOrDying()) {
            this.kills++;
            it.remove();
         } else if (jetzt - e.getValue() > 5000L || e.getKey().isRemoved()) {
            it.remove();
         }
      }

      boolean tot = this.player().isDeadOrDying();
      if (tot && !this.warTot) {
         this.tode++;
      }

      this.warTot = tot;
      Vec3 hier = this.player().position();
      if (this.letzte != null) {
         double dx = hier.x - this.letzte.x;
         double dz = hier.z - this.letzte.z;
         double schritt = Math.sqrt(dx * dx + dz * dz);
         if (schritt < 10.0) {
            this.strecke += schritt;
         }
      }

      this.letzte = hier;
   }

   @Override
   public void vorbereiten() {
      long sekunden = (System.currentTimeMillis() - this.start) / 1000L;
      this.zeilen[0] = String.format(Locale.ROOT, "Zeit %d:%02d:%02d", sekunden / 3600L, sekunden / 60L % 60L, sekunden % 60L);
      this.zeilen[1] = "Bloecke " + this.bloecke;
      this.zeilen[2] = "Kills " + this.kills;
      this.zeilen[3] = "Tode " + this.tode;
      this.zeilen[4] = this.strecke >= 1000.0
         ? String.format(Locale.ROOT, "Strecke %.2f km", this.strecke / 1000.0)
         : String.format(Locale.ROOT, "Strecke %d m", (int)this.strecke);
   }

   @Override
   public float breite(HudZeichner z) {
      float w = 70.0F;

      for (String zeile : this.zeilen) {
         if (zeile != null) {
            w = Math.max(w, (float)(z.breite(zeile) + 8));
         }
      }

      return w;
   }

   @Override
   public float hoehe() {
      return 64.0F;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      z.rundRect(x, y, this.breite(z), this.hoehe(), 3.0F, -1726999520);
      z.text("Session", x + 4.0F, y + 3.0F, -12848940, true);

      for (int i = 0; i < this.zeilen.length; i++) {
         if (this.zeilen[i] != null) {
            z.text(this.zeilen[i], x + 4.0F, y + 14.0F + i * 10, -854529, true);
         }
      }
   }
}
