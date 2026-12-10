package net.glowcube.client.module.combat;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.BlockUtils;
import net.glowcube.client.util.DamageUtils;
import net.glowcube.client.util.FindItemResult;
import net.glowcube.client.util.Ids;
import net.glowcube.client.util.InvUtils;
import net.glowcube.client.util.Ziele;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class BedAura extends Module {
   private static final Direction[] SEITEN = new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
   private final NumberSetting reichweite = this.register(new NumberSetting("Reichweite", "Wie weit Betten gelegt und gezuendet werden", 4.5, 2.0, 6.0, 0.5));
   private final NumberSetting zielReichweite = this.register(new NumberSetting("Zielreichweite", "Wie weit nach Zielen gesucht wird", 10.0, 4.0, 16.0, 1.0));
   private final NumberSetting minSchaden = this.register(new NumberSetting("Min Schaden", "So viel muss das Ziel mindestens abbekommen", 6.0, 0.0, 36.0, 0.5));
   private final NumberSetting maxSelbst = this.register(
      new NumberSetting("Max Selbstschaden", "So viel darf man selbst hoechstens abbekommen", 8.0, 0.0, 36.0, 0.5)
   );
   private final NumberSetting pause = this.register(new NumberSetting("Pause", "Ticks zwischen zwei Betten", 8.0, 1.0, 40.0, 1.0));
   private final BooleanSetting spieler = this.register(new BooleanSetting("Spieler", "Spieler angreifen", true));
   private final BooleanSetting monster = this.register(new BooleanSetting("Monster", "Monster angreifen", false));
   private final BooleanSetting nurWoEsKnallt = this.register(new BooleanSetting("Nur Nether/End", "Nur dort, wo Betten wirklich explodieren", true));
   private final BooleanSetting nichtSterben = this.register(new BooleanSetting("Nicht sterben", "Nie etwas tun, das einen selbst toeten wuerde", true));
   private int warten;
   private LivingEntity ziel;

   public BedAura() {
      super("BedAura", "Legt Betten neben das Ziel und sprengt sie (Nether/End)", Category.COMBAT);
   }

   @Override
   public void onTick() {
      if (this.nurWoEsKnallt.get() && this.level().dimension() != Level.NETHER && this.level().dimension() != Level.END) {
         this.ziel = null;
      } else if (this.warten > 0) {
         this.warten--;
      } else {
         this.ziel = Ziele.naechstes(this.zielReichweite.get(), this.spieler.get(), this.monster.get());
         if (this.ziel != null) {
            if (this.zuenden()) {
               this.warten = this.pause.getInt();
            } else {
               if (this.legen()) {
                  this.warten = 1;
               }
            }
         }
      }
   }

   private boolean lohnt(Vec3 knall) {
      if (DamageUtils.bettSchaden(this.ziel, knall) < this.minSchaden.get()) {
         return false;
      } else {
         float selbst = !this.player().isCreative() && !this.player().isSpectator() ? DamageUtils.bettSchaden(this.player(), knall) : 0.0F;
         return selbst > this.maxSelbst.get() ? false : !this.nichtSterben.get() || selbst < this.player().getHealth() + this.player().getAbsorptionAmount();
      }
   }

   private boolean zuenden() {
      double r = this.reichweite.get();
      int ri = (int)Math.ceil(r);
      BlockPos mitte = this.player().blockPosition();
      Vec3 auge = this.player().getEyePosition();
      BlockPos bestes = null;
      double besterAbstand = Double.MAX_VALUE;

      for (int dx = -ri; dx <= ri; dx++) {
         for (int dy = -ri; dy <= ri; dy++) {
            for (int dz = -ri; dz <= ri; dz++) {
               BlockPos b = mitte.offset(dx, dy, dz);
               if (Ids.block(this.level().getBlockState(b)).endsWith("_bed")) {
                  Vec3 knall = Vec3.atCenterOf(b);
                  if (!(auge.distanceTo(knall) > r) && this.lohnt(knall)) {
                     double abstand = knall.distanceToSqr(this.ziel.position());
                     if (abstand < besterAbstand) {
                        besterAbstand = abstand;
                        bestes = b;
                     }
                  }
               }
            }
         }
      }

      if (bestes == null) {
         return false;
      } else {
         BlockUtils.benutzen(new BlockHitResult(Vec3.atCenterOf(bestes), Direction.UP, bestes, false), InteractionHand.MAIN_HAND, true);
         return true;
      }
   }

   private boolean legen() {
      FindItemResult bett = InvUtils.findeInHotbar(stack -> Ids.item(stack).endsWith("_bed"));
      if (!bett.found()) {
         return false;
      } else {
         BlockPos fuesse = this.ziel.blockPosition();
         Vec3 auge = this.player().getEyePosition();
         BlockPos besterFuss = null;
         Direction besteSeite = null;
         float besterSchaden = 0.0F;

         for (int hoch = 0; hoch <= 1; hoch++) {
            for (Direction seite : SEITEN) {
               BlockPos kopf = fuesse.relative(seite).above(hoch);
               BlockPos fuss = kopf.relative(seite);
               if (this.level().getBlockState(kopf).canBeReplaced()
                  && this.level().getBlockState(fuss).canBeReplaced()
                  && !(auge.distanceTo(Vec3.atCenterOf(fuss)) > this.reichweite.get())) {
                  Vec3 knall = Vec3.atCenterOf(kopf);
                  if (this.lohnt(knall)) {
                     float schaden = DamageUtils.bettSchaden(this.ziel, knall);
                     if (schaden > besterSchaden) {
                        besterSchaden = schaden;
                        besterFuss = fuss;
                        besteSeite = seite;
                     }
                  }
               }
            }
         }

         if (besterFuss == null) {
            return false;
         } else {
            float gier = besteSeite.getOpposite().toYRot();
            float alt = this.player().getYRot();
            this.player().connection.send(new Rot(gier, this.player().getXRot(), this.player().onGround(), this.player().horizontalCollision));
            this.player().setYRot(gier);
            boolean ok = BlockUtils.setzen(besterFuss, bett, false, 0, true, false);
            this.player().setYRot(alt);
            return ok;
         }
      }
   }

   @Override
   public String hudSuffix() {
      return this.ziel == null ? null : this.ziel.getName().getString();
   }
}
