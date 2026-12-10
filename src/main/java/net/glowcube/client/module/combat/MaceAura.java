package net.glowcube.client.module.combat;

import java.util.Comparator;
import java.util.List;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.render.Netz;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class MaceAura extends Module {
   private final NumberSetting range = this.register(new NumberSetting("Range", "Reichweite", 4.0, 1.0, 6.0, 0.1));
   private final NumberSetting zusatzHoehe = this.register(
      new NumberSetting("Zusatzhoehe", "Wie viel Fallhoehe zusaetzlich vorgegaukelt wird - mehr Schaden", 0.0, 0.0, 100.0, 1.0)
   );
   private final BooleanSetting players = this.register(new BooleanSetting("Players", "Spieler", true));
   private final BooleanSetting hostile = this.register(new BooleanSetting("Hostile", "Monster", true));
   private final BooleanSetting passive = this.register(new BooleanSetting("Passive", "Tiere", false));
   private final BooleanSetting autoSwitch = this.register(new BooleanSetting("AutoSwitch", "Auf die Keule wechseln", true));
   private final BooleanSetting swapBack = this.register(new BooleanSetting("SwapBack", "Danach zurueck auf das vorherige Feld", true));
   private final NumberSetting hitDelay = this.register(new NumberSetting("HitDelay", "Ticks zwischen zwei Schlaegen", 10.0, 0.0, 40.0, 1.0));
   private int vorherigesFeld = -1;
   private boolean gewechselt;
   private int wartet;

   public MaceAura() {
      super("MaceAura", "Schlaegt Ziele mit der Keule und loest den Schmetterschlag aus", Category.COMBAT);
   }

   @Override
   public void onDisable() {
      this.zuruecktauschen();
   }

   @Override
   public void onTick() {
      if (!this.player().isAlive()) {
         this.zuruecktauschen();
      } else {
         int keulenFeld = this.keuleInHotbar();
         if (keulenFeld < 0) {
            this.zuruecktauschen();
         } else {
            LivingEntity ziel = this.zielSuchen();
            if (ziel == null) {
               this.zuruecktauschen();
            } else if (this.wartet > 0) {
               this.wartet--;
            } else {
               if (this.autoSwitch.get() && this.player().getInventory().getSelectedSlot() != keulenFeld) {
                  if (!this.gewechselt) {
                     this.vorherigesFeld = this.player().getInventory().getSelectedSlot();
                     this.gewechselt = true;
                  }

                  this.player().getInventory().setSelectedSlot(keulenFeld);
               }

               if (this.player().getMainHandItem().getItem() instanceof MaceItem && !this.player().isFallFlying()) {
                  this.fallVorgaukeln(0.0);
                  this.fallVorgaukeln(1.501 + this.zusatzHoehe.get());
                  this.fallVorgaukeln(0.0);
               }

               mc.gameMode.attack(this.player(), ziel);
               Netz.schwingen(InteractionHand.MAIN_HAND);
               this.player().resetAttackStrengthTicker();
               this.wartet = this.hitDelay.getInt();
            }
         }
      }
   }

   private void fallVorgaukeln(double hoehe) {
      this.player().connection.send(new Pos(this.player().getX(), this.player().getY() + hoehe, this.player().getZ(), false, false));
   }

   private int keuleInHotbar() {
      for (int feld = 0; feld < 9; feld++) {
         if (this.player().getInventory().getItem(feld).getItem() instanceof MaceItem) {
            return feld;
         }
      }

      return -1;
   }

   private LivingEntity zielSuchen() {
      AABB feld = this.player().getBoundingBox().inflate(this.range.get());
      List<Entity> gefunden = this.level().getEntities(this.player(), feld, e -> e instanceof LivingEntity lebend && this.taugt(lebend));
      gefunden.sort(Comparator.comparingDouble(e -> e.distanceToSqr(this.player())));
      return gefunden.isEmpty() ? null : (LivingEntity)gefunden.get(0);
   }

   private boolean taugt(LivingEntity wesen) {
      if (wesen != this.player() && wesen.isAlive() && !wesen.isInvulnerable()) {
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
         } else if (wesen.distanceTo(this.player()) > this.range.get()) {
            return false;
         } else {
            AABB box = wesen.getBoundingBox();
            Vec3 auge = this.player().getEyePosition();
            Vec3[] punkte = new Vec3[]{wesen.getEyePosition(), box.getCenter(), new Vec3(box.getCenter().x, box.minY + 0.1, box.getCenter().z)};

            for (Vec3 punkt : punkte) {
               if (this.level().clip(new ClipContext(auge, punkt, Block.COLLIDER, Fluid.NONE, this.player())).getType() == Type.MISS) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private void zuruecktauschen() {
      if (this.gewechselt && this.swapBack.get() && this.vorherigesFeld >= 0 && this.inGame()) {
         this.player().getInventory().setSelectedSlot(this.vorherigesFeld);
      }

      this.gewechselt = false;
      this.vorherigesFeld = -1;
   }
}
