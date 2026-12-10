package net.glowcube.client.module.misc;

import java.util.Locale;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.integration.SeedBridge;
import net.glowcube.client.render.Netz;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class SeedHunt extends Module {
   private final ModeSetting mode = this.register(new ModeSetting("Mode", "Fliegen oder am Boden laufen", "Fliegen", "Fliegen", "Laufen"));
   private final NumberSetting speed = this.register(new NumberSetting("Speed", "Bloecke pro Tick - hoch heisst schnell", 2.5, 0.2, 6.0, 0.1));
   private final NumberSetting height = this.register(new NumberSetting("Height", "Bloecke ueber dem Boden, nicht ueber dem Meer", 12.0, 2.0, 80.0, 2.0));
   private final NumberSetting spacing = this.register(new NumberSetting("Spacing", "Abstand der Bahnen - kleiner heisst dichter", 128.0, 32.0, 384.0, 16.0));
   private final BooleanSetting stopOnSeed = this.register(new BooleanSetting("StopOnSeed", "Aufhoeren, sobald der Seed da ist", true));
   private final BooleanSetting autoStart = this.register(new BooleanSetting("AutoStart", "Beim Betreten einer Welt von selbst losfliegen", false));
   private final NumberSetting report = this.register(new NumberSetting("Report", "Sekunden zwischen zwei Standmeldungen", 5.0, 1.0, 60.0, 1.0));
   private Vec3 anker = Vec3.ZERO;
   private double winkel;
   private int ticks;
   private double gefahren;

   public SeedHunt() {
      super("SeedHunt", "Faehrt Flaeche ab und meldet den Fortschritt", Category.MISC, 5);
   }

   public boolean autoStart() {
      return this.autoStart.get();
   }

   @Override
   public void onEnable() {
      if (this.inGame()) {
         this.anker = this.player().position();
         this.winkel = 0.0;
         this.ticks = 0;
         this.gefahren = 0.0;
         this.melden("SeedHunt laeuft - " + this.mode.get().toLowerCase(Locale.ROOT));
      }
   }

   @Override
   public void onDisable() {
      if (this.inGame()) {
         Vec3 jetzt = this.player().getDeltaMovement();
         this.player().setDeltaMovement(0.0, jetzt.y, 0.0);
      }
   }

   @Override
   public void onTick() {
      if (this.stopOnSeed.get() && SeedBridge.seed() != null) {
         this.melden("Seed gefunden: " + SeedBridge.seed());
         this.setEnabled(false);
      } else {
         double tempo = this.speed.get();
         double radius = Math.max(4.0, this.spacing.get() * this.winkel / (Math.PI * 2));
         this.winkel += tempo / radius;
         this.gefahren += tempo;
         Vec3 ziel = new Vec3(this.anker.x + Math.cos(this.winkel) * radius, this.player().position().y, this.anker.z + Math.sin(this.winkel) * radius);
         Vec3 hier = this.player().position();
         double dx = ziel.x - hier.x;
         double dz = ziel.z - hier.z;
         double laenge = Math.sqrt(dx * dx + dz * dz);
         if (!(laenge < 0.01)) {
            double vx = dx / laenge * tempo;
            double vz = dz / laenge * tempo;
            if (this.mode.is("Laufen")) {
               this.player().setDeltaMovement(vx, this.player().getDeltaMovement().y, vz);
               this.player().setSprinting(true);
            } else {
               int boden = this.level().getHeight(Types.MOTION_BLOCKING, (int)Math.floor(hier.x), (int)Math.floor(hier.z));
               double wunsch = boden + this.height.get();
               double dy = Math.max(-tempo, Math.min(tempo, wunsch - hier.y));
               this.player().setDeltaMovement(vx, dy, vz);
               this.player().setOnGround(false);
               this.player().resetFallDistance();
            }

            this.player().setYRot((float)Math.toDegrees(Math.atan2(-vx, vz)));
            if (++this.ticks >= this.report.getInt() * 20) {
               this.ticks = 0;
               this.melden(this.stand());
            }
         }
      }
   }

   private String stand() {
      Double bits = SeedBridge.bits();
      String fortschritt = bits == null ? "SeedCracker nicht da" : String.format(Locale.ROOT, "%.1f Bit", bits);
      return String.format(
         Locale.ROOT, "%s  |  %.0f Bloecke  |  Radius %.0f", fortschritt, this.gefahren, Math.max(4.0, this.spacing.get() * this.winkel / (Math.PI * 2))
      );
   }

   private void melden(String text) {
      if (this.inGame()) {
         Netz.nachricht(Component.literal("[GlowCube] " + text), true);
      }
   }

   @Override
   public String hudSuffix() {
      Double bits = SeedBridge.bits();
      return bits == null ? this.mode.get() : String.format(Locale.ROOT, "%.1f Bit", bits);
   }
}
