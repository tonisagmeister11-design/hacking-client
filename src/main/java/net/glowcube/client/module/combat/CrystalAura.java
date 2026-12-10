package net.glowcube.client.module.combat;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.DamageUtils;
import net.glowcube.client.util.FindItemResult;
import net.glowcube.client.util.Ids;
import net.glowcube.client.util.InvUtils;
import net.glowcube.client.util.Ziele;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class CrystalAura extends Module {
   private final NumberSetting reichweite = this.register(new NumberSetting("Reichweite", "Wie weit gelegt und geschlagen wird", 4.5, 2.0, 6.0, 0.5));
   private final NumberSetting zielReichweite = this.register(new NumberSetting("Zielreichweite", "Wie weit nach Zielen gesucht wird", 10.0, 4.0, 16.0, 1.0));
   private final NumberSetting minSchaden = this.register(new NumberSetting("Min Schaden", "So viel muss das Ziel mindestens abbekommen", 6.0, 0.0, 36.0, 0.5));
   private final NumberSetting maxSelbst = this.register(
      new NumberSetting("Max Selbstschaden", "So viel darf man selbst hoechstens abbekommen", 8.0, 0.0, 36.0, 0.5)
   );
   private final NumberSetting legePause = this.register(new NumberSetting("Lege-Pause", "Ticks zwischen zwei gelegten Kristallen", 2.0, 0.0, 10.0, 1.0));
   private final NumberSetting schlagPause = this.register(
      new NumberSetting("Schlag-Pause", "Ticks zwischen zwei zerschlagenen Kristallen", 2.0, 0.0, 10.0, 1.0)
   );
   private final BooleanSetting spieler = this.register(new BooleanSetting("Spieler", "Spieler angreifen", true));
   private final BooleanSetting monster = this.register(new BooleanSetting("Monster", "Monster angreifen", false));
   private final BooleanSetting nichtSterben = this.register(new BooleanSetting("Nicht sterben", "Nie etwas tun, das einen selbst toeten wuerde", true));
   private final BooleanSetting wechseln = this.register(new BooleanSetting("Wechseln", "Von selbst auf die Kristalle in der Hotbar wechseln", true));
   private int legeWarten;
   private int schlagWarten;
   private LivingEntity ziel;

   public CrystalAura() {
      super("CrystalAura", "Legt und zuendet End-Kristalle am Ziel", Category.COMBAT);
   }

   @Override
   public void onTick() {
      this.ziel = Ziele.naechstes(this.zielReichweite.get(), this.spieler.get(), this.monster.get());
      if (this.ziel != null) {
         if (this.schlagWarten > 0) {
            this.schlagWarten--;
         } else {
            this.zerschlagen();
         }

         if (this.legeWarten > 0) {
            this.legeWarten--;
         } else {
            this.legen();
         }
      }
   }

   private boolean lohnt(Vec3 knall) {
      float aufsZiel = DamageUtils.kristallSchaden(this.ziel, knall);
      if (aufsZiel < this.minSchaden.get()) {
         return false;
      } else {
         float selbst = this.selbstSchaden(knall);
         return selbst > this.maxSelbst.get() ? false : !this.nichtSterben.get() || selbst < this.player().getHealth() + this.player().getAbsorptionAmount();
      }
   }

   private float selbstSchaden(Vec3 knall) {
      return !this.player().isCreative() && !this.player().isSpectator() ? DamageUtils.kristallSchaden(this.player(), knall) : 0.0F;
   }

   private void zerschlagen() {
      double r = this.reichweite.get();

      for (Entity wesen : this.level().entitiesForRendering()) {
         if (Ids.wesen(wesen).equals("end_crystal") && !(this.player().distanceTo(wesen) > r) && this.lohnt(wesen.position())) {
            mc.gameMode.attack(this.player(), wesen);
            Netz.schwingen(InteractionHand.MAIN_HAND);
            this.schlagWarten = this.schlagPause.getInt();
            return;
         }
      }
   }

   private void legen() {
      FindItemResult kristall = InvUtils.findeInHotbar(stack -> Ids.item(stack).equals("end_crystal"));
      if (kristall.found()) {
         double r = this.reichweite.get();
         int ri = (int)Math.ceil(r);
         BlockPos mitte = this.player().blockPosition();
         Vec3 auge = this.player().getEyePosition();
         BlockPos beste = null;
         float besterSchaden = 0.0F;

         for (int dx = -ri; dx <= ri; dx++) {
            for (int dy = -ri; dy <= ri; dy++) {
               for (int dz = -ri; dz <= ri; dz++) {
                  BlockPos b = mitte.offset(dx, dy, dz);
                  String id = Ids.block(this.level().getBlockState(b));
                  if (id.equals("obsidian") || id.equals("bedrock")) {
                     BlockPos oben = b.above();
                     if (this.level().getBlockState(oben).isAir()
                        && !(auge.distanceTo(Vec3.atCenterOf(b)) > r)
                        && this.level().getEntities((Entity)null, new AABB(oben).expandTowards(0.0, 1.0, 0.0)).isEmpty()) {
                        Vec3 knall = new Vec3(b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5);
                        if (this.lohnt(knall)) {
                           float schaden = DamageUtils.kristallSchaden(this.ziel, knall);
                           if (schaden > besterSchaden) {
                              besterSchaden = schaden;
                              beste = b;
                           }
                        }
                     }
                  }
               }
            }
         }

         if (beste != null) {
            InteractionHand hand = kristall.isOffhand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (hand == InteractionHand.MAIN_HAND && this.player().getInventory().getSelectedSlot() != kristall.slot()) {
               if (!this.wechseln.get()) {
                  return;
               }

               InvUtils.tausche(kristall.slot(), false);
            }

            BlockHitResult treffer = new BlockHitResult(Vec3.atCenterOf(beste).add(0.0, 0.5, 0.0), Direction.UP, beste, false);
            mc.gameMode.useItemOn(this.player(), hand, treffer);
            Netz.schwingen(hand);
            this.legeWarten = this.legePause.getInt();
         }
      }
   }

   @Override
   public String hudSuffix() {
      return this.ziel == null ? null : this.ziel.getName().getString();
   }
}
