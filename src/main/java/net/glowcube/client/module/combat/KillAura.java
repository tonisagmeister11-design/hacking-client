package net.glowcube.client.module.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.render.Netz;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class KillAura extends Module {
   private static KillAura instanz;
   private static LivingEntity erzwungenesZiel;
   private final ModeSetting priority = this.register(
      new ModeSetting("Priority", "Wonach das erste Ziel gewaehlt wird", "Blickwinkel", "Blickwinkel", "Naehe", "Wenig Leben", "Viel Leben")
   );
   private final NumberSetting maxTargets = this.register(new NumberSetting("MaxTargets", "Wie viele gleichzeitig getroffen werden", 1.0, 1.0, 10.0, 1.0));
   private final NumberSetting range = this.register(new NumberSetting("Range", "Reichweite im Freien", 4.0, 1.0, 6.0, 0.1));
   private final NumberSetting wallsRange = this.register(new NumberSetting("WallsRange", "Reichweite durch Waende - 0 heisst gar nicht", 0.0, 0.0, 6.0, 0.1));
   private final BooleanSetting players = this.register(new BooleanSetting("Players", "Spieler", true));
   private final BooleanSetting hostile = this.register(new BooleanSetting("Hostile", "Monster", true));
   private final BooleanSetting passive = this.register(new BooleanSetting("Passive", "Tiere", false));
   private final BooleanSetting ignoreNamed = this.register(new BooleanSetting("IgnoreNamed", "Benannte in Ruhe lassen", false));
   private final BooleanSetting ignoreTamed = this.register(new BooleanSetting("IgnoreTamed", "Gezaehmte in Ruhe lassen", true));
   private final BooleanSetting onlyOnClick = this.register(new BooleanSetting("OnlyOnClick", "Nur solange die Angriffstaste gehalten wird", false));
   private final BooleanSetting onlyOnLook = this.register(new BooleanSetting("OnlyOnLook", "Nur, was unter dem Fadenkreuz liegt", false));
   private final BooleanSetting pauseOnUse = this.register(new BooleanSetting("PauseOnUse", "Aussetzen beim Abbauen und Benutzen", true));
   private final BooleanSetting autoSwitch = this.register(new BooleanSetting("AutoSwitch", "Auf eine Waffe wechseln", false));
   private final BooleanSetting swapBack = this.register(new BooleanSetting("SwapBack", "Danach zurueck auf das vorherige Feld", true));
   private final BooleanSetting waitCooldown = this.register(new BooleanSetting("Cooldown", "Auf die Waffenaufladung warten", true));
   private final NumberSetting hitDelay = this.register(new NumberSetting("HitDelay", "Ticks zwischen zwei Schlaegen", 0.0, 0.0, 20.0, 1.0));
   private final List<LivingEntity> ziele = new ArrayList<>();
   private int vorherigesFeld = -1;
   private boolean gewechselt;
   private int wartet;

   public KillAura() {
      super("KillAura", "Greift Ziele in Reichweite an", Category.COMBAT, 21);
      instanz = this;
   }

   @Override
   public void onDisable() {
      this.aufhoeren();
   }

   @Override
   public void onTick() {
      if (!this.player().isAlive()) {
         this.aufhoeren();
      } else if (this.pauseOnUse.get() && this.player().isUsingItem()) {
         this.aufhoeren();
      } else if (this.onlyOnClick.get() && !mc.options.keyAttack.isDown()) {
         this.aufhoeren();
      } else {
         this.ziele.clear();
         if (this.onlyOnLook.get()) {
            if ((mc.hitResult instanceof EntityHitResult treffer ? treffer.getEntity() : null) instanceof LivingEntity lebend && this.taugt(lebend)) {
               this.ziele.add(lebend);
            }
         } else {
            this.sammeln();
         }

         if (this.ziele.isEmpty()) {
            this.aufhoeren();
         } else if (this.wartet > 0) {
            this.wartet--;
         } else if (!this.waitCooldown.get() || !(this.player().getAttackStrengthScale(0.0F) < 1.0F)) {
            if (this.autoSwitch.get()) {
               this.waffeWaehlen();
            }

            for (LivingEntity ziel : this.ziele) {
               mc.gameMode.attack(this.player(), ziel);
               Netz.schwingen(InteractionHand.MAIN_HAND);
               this.player().resetAttackStrengthTicker();
            }

            this.wartet = this.hitDelay.getInt();
         }
      }
   }

   private void sammeln() {
      double weite = Math.max(this.range.get(), this.wallsRange.get());
      AABB feld = this.player().getBoundingBox().inflate(weite);
      List<Entity> gefunden = this.level().getEntities(this.player(), feld, ex -> ex instanceof LivingEntity lebend && this.taugt(lebend));
      gefunden.sort(this.reihenfolge());

      for (Entity e : gefunden) {
         if (this.ziele.size() >= this.maxTargets.getInt()) {
            break;
         }

         this.ziele.add((LivingEntity)e);
      }
   }

   private Comparator<Entity> reihenfolge() {
      if (this.priority.is("Naehe")) {
         return Comparator.comparingDouble(e -> e.distanceToSqr(this.player()));
      } else if (this.priority.is("Wenig Leben")) {
         return Comparator.comparingDouble(e -> ((LivingEntity)e).getHealth());
      } else {
         return this.priority.is("Viel Leben")
            ? Comparator.comparingDouble(e -> -((LivingEntity)e).getHealth())
            : Comparator.comparingDouble(this::winkelAbstand);
      }
   }

   private double winkelAbstand(Entity ziel) {
      Vec3 hin = ziel.getBoundingBox()
         .getCenter()
         .subtract(this.player().getEyePosition(1.0F).x, this.player().getEyePosition(1.0F).y, this.player().getEyePosition(1.0F).z);
      Vec3 blick = this.player().getViewVector(1.0F);
      double laenge = Math.sqrt(hin.x * hin.x + hin.y * hin.y + hin.z * hin.z);
      if (laenge == 0.0) {
         return 0.0;
      } else {
         double punkt = (hin.x * blick.x + hin.y * blick.y + hin.z * blick.z) / laenge;
         return Math.toDegrees(Math.acos(Math.clamp(punkt, -1.0, 1.0)));
      }
   }

   private boolean taugt(LivingEntity wesen) {
      if (wesen == this.player() || !wesen.isAlive() || wesen.isInvulnerable()) {
         return false;
      } else if (erzwungenesZiel != null && wesen != erzwungenesZiel) {
         return false;
      } else if (this.ignoreNamed.get() && wesen.hasCustomName()) {
         return false;
      } else if (this.ignoreTamed.get() && wesen instanceof TamableAnimal zahm && zahm.isTame()) {
         return false;
      } else {
         boolean erlaubt;
         if (wesen instanceof Player) {
            erlaubt = this.players.get();
         } else if (wesen instanceof Monster) {
            erlaubt = this.hostile.get();
         } else if (wesen instanceof Animal) {
            erlaubt = this.passive.get();
         } else {
            erlaubt = false;
         }

         if (!erlaubt) {
            return false;
         } else {
            double abstand = wesen.distanceTo(this.player());
            boolean frei = this.sichtFrei(wesen);
            return frei ? abstand <= this.range.get() : abstand <= this.wallsRange.get();
         }
      }
   }

   private boolean sichtFrei(LivingEntity wesen) {
      Vec3 auge = this.player().getEyePosition();
      AABB box = wesen.getBoundingBox();
      Vec3[] punkte = new Vec3[]{wesen.getEyePosition(), box.getCenter(), new Vec3(box.getCenter().x, box.minY + 0.1, box.getCenter().z)};

      for (Vec3 punkt : punkte) {
         BlockHitResult treffer = this.level().clip(new ClipContext(auge, punkt, Block.COLLIDER, Fluid.NONE, this.player()));
         if (treffer.getType() == Type.MISS) {
            return true;
         }
      }

      return false;
   }

   private void waffeWaehlen() {
      int beste = -1;

      for (int feld = 0; feld < 9; feld++) {
         ItemStack stack = this.player().getInventory().getItem(feld);
         if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)) {
            beste = feld;
            break;
         }
      }

      if (beste >= 0) {
         if (!this.gewechselt) {
            this.vorherigesFeld = this.player().getInventory().getSelectedSlot();
            this.gewechselt = true;
         }

         this.player().getInventory().setSelectedSlot(beste);
      }
   }

   private void aufhoeren() {
      this.ziele.clear();
      if (this.gewechselt && this.swapBack.get() && this.vorherigesFeld >= 0 && this.inGame()) {
         this.player().getInventory().setSelectedSlot(this.vorherigesFeld);
      }

      this.gewechselt = false;
      this.vorherigesFeld = -1;
   }

   @Override
   public String hudSuffix() {
      return this.ziele.isEmpty() ? this.range.display() : this.ziele.size() + " Ziel(e)";
   }

   public static LivingEntity aktuellesZiel() {
      return instanz != null && instanz.isEnabled() && !instanz.ziele.isEmpty() ? instanz.ziele.get(0) : null;
   }

   public static void nurZiel(LivingEntity ziel) {
      erzwungenesZiel = ziel;
   }
}
