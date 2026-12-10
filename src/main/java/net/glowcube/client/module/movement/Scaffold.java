package net.glowcube.client.module.movement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BlockListSetting;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.BlockUtils;
import net.glowcube.client.util.FindItemResult;
import net.glowcube.client.util.InvUtils;
import net.glowcube.client.util.PlayerUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Scaffold extends Module {
   private final BlockListSetting bloecke = this.register(new BlockListSetting("Bloecke", "Welche Bloecke gesetzt werden duerfen"));
   private final ModeSetting listenArt = this.register(
      new ModeSetting("Listenart", "Schwarz sperrt die Liste, Weiss erlaubt nur sie", "Schwarzliste", "Schwarzliste", "Weissliste")
   );
   private final BooleanSetting schnellturm = this.register(new BooleanSetting("Schnellturm", "Beim Halten der Sprungtaste zuegig nach oben bauen", false));
   private final NumberSetting turmTempo = this.register(new NumberSetting("Turmtempo", "Wie schnell dabei gestiegen wird", 0.5, 0.0, 1.0, 0.05));
   private final BooleanSetting turmInBewegung = this.register(new BooleanSetting("Turm in Bewegung", "Auch tuermen, waehrend man laeuft", false));
   private final BooleanSetting nurBeiKlick = this.register(
      new BooleanSetting("Nur bei Klick", "Nur setzen, solange die rechte Maustaste gehalten wird", false)
   );
   private final BooleanSetting schwingen = this.register(new BooleanSetting("Schwingen", "Die Hand sichtbar bewegen", false));
   private final BooleanSetting tauschen = this.register(new BooleanSetting("Umgreifen", "Von selbst auf einen passenden Block wechseln", true));
   private final BooleanSetting drehen = this.register(new BooleanSetting("Drehen", "Dem Server die passende Blickrichtung melden", true));
   private final BooleanSetting inDieLuft = this.register(
      new BooleanSetting("Luftbau", "Auch ohne Nachbarblock setzen - laesst sich nur auf eigenen Servern nutzen", false)
   );
   private final NumberSetting vorlauf = this.register(new NumberSetting("Vorlauf", "Wie weit vor den Fuessen gesetzt wird", 0.0, 0.0, 1.0, 0.05));
   private final NumberSetting reichweite = this.register(new NumberSetting("Umkreis", "Wie weit entfernt eine Ersatzstelle liegen darf", 4.0, 0.0, 8.0, 0.5));
   private final NumberSetting radius = this.register(new NumberSetting("Luftbau-Radius", "Wie breit im Luftbau gesetzt wird", 0.0, 0.0, 6.0, 1.0));
   private final NumberSetting proTick = this.register(new NumberSetting("Bloecke je Tick", "Wie viele Bloecke im Luftbau gleichzeitig", 3.0, 1.0, 12.0, 1.0));
   private final MutableBlockPos stelle = new MutableBlockPos();

   public Scaffold() {
      super("Scaffold", "Baut den Boden unter dir mit", Category.MOVEMENT);
   }

   @Override
   public void onTick() {
      if (!this.nurBeiKlick.get() || mc.options.keyUse.isDown()) {
         Vec3 unterFuss = this.player().position().add(this.player().getDeltaMovement()).add(0.0, -0.75, 0.0);
         if (this.inDieLuft.get()) {
            this.stelle.set(unterFuss.x, unterFuss.y, unterFuss.z);
         } else {
            Vec3 pos = this.player().position();
            if (this.vorlauf.get() != 0.0
               && !this.tuermt()
               && !this.level().getBlockState(this.player().blockPosition().below()).getCollisionShape(this.level(), this.player().blockPosition()).isEmpty()) {
               Vec3 richtung = Vec3.directionFromRotation(0.0F, this.player().getYRot()).multiply(this.vorlauf.get(), 0.0, this.vorlauf.get());
               if (mc.options.keyUp.isDown()) {
                  pos = pos.add(richtung.x, 0.0, richtung.z);
               }

               if (mc.options.keyDown.isDown()) {
                  pos = pos.add(-richtung.x, 0.0, -richtung.z);
               }

               if (mc.options.keyLeft.isDown()) {
                  pos = pos.add(richtung.z, 0.0, -richtung.x);
               }

               if (mc.options.keyRight.isDown()) {
                  pos = pos.add(-richtung.z, 0.0, richtung.x);
               }
            }

            this.stelle.set(pos.x, unterFuss.y, pos.z);
         }

         if (mc.options.keyShift.isDown() && !mc.options.keyJump.isDown() && this.player().getY() + unterFuss.y > -1.0) {
            this.stelle.setY(this.stelle.getY() - 1);
         }

         if (this.stelle.getY() >= this.player().blockPosition().getY()) {
            this.stelle.setY(this.player().blockPosition().getY() - 1);
         }

         BlockPos wunsch = this.stelle.immutable();
         if (!this.inDieLuft.get() && BlockUtils.setzSeite(this.stelle) == null) {
            BlockPos ersatz = this.naechsteMoegliche(wunsch);
            if (ersatz == null) {
               return;
            }

            this.stelle.set(ersatz);
         }

         if (this.inDieLuft.get()) {
            this.luftbau();
         } else {
            this.setzen(this.stelle);
         }

         this.schnellturmSchritt();
      }
   }

   private BlockPos naechsteMoegliche(BlockPos wunsch) {
      List<BlockPos> treffer = new ArrayList<>();
      double weite = this.reichweite.get();
      MutableBlockPos probe = new MutableBlockPos();

      for (int x = (int)(this.player().getX() - weite); x < this.player().getX() + weite; x++) {
         for (int z = (int)(this.player().getZ() - weite); z < this.player().getZ() + weite; z++) {
            int vonY = (int)Math.max((double)this.level().getMinY(), this.player().getY() - weite);
            int bisY = (int)Math.min((double)this.level().getMaxY(), this.player().getY() + weite);

            for (int y = vonY; y < bisY; y++) {
               probe.set(x, y, z);
               if (BlockUtils.setzSeite(probe) != null && BlockUtils.kannSetzen(probe)) {
                  Direction seite = BlockUtils.naechsteSetzSeite(probe);
                  if (seite != null && !(this.player().getEyePosition().distanceToSqr(Vec3.atCenterOf(probe.relative(seite))) > 36.0)) {
                     treffer.add(probe.immutable());
                  }
               }
            }
         }
      }

      if (treffer.isEmpty()) {
         return null;
      } else {
         treffer.sort(Comparator.comparingDouble(p -> p.distSqr(wunsch)));
         return treffer.get(0);
      }
   }

   private void luftbau() {
      List<BlockPos> ziele = new ArrayList<>();
      double r = this.radius.get();

      for (int x = (int)(this.stelle.getX() - r); x <= this.stelle.getX() + r; x++) {
         for (int z = (int)(this.stelle.getZ() - r); z <= this.stelle.getZ() + r; z++) {
            BlockPos pos = new BlockPos(x, this.stelle.getY(), z);
            if (this.player().position().distanceTo(Vec3.atCenterOf(pos)) <= r || x == this.stelle.getX() && z == this.stelle.getZ()) {
               ziele.add(pos);
            }
         }
      }

      if (!ziele.isEmpty()) {
         ziele.sort(Comparator.comparingDouble(PlayerUtils::abstandQuadrat));
         int gesetzt = 0;

         for (BlockPos pos : ziele) {
            if (this.setzen(pos)) {
               gesetzt++;
            }

            if (gesetzt >= this.proTick.getInt()) {
               break;
            }
         }
      }
   }

   private void schnellturmSchritt() {
      FindItemResult fund = InvUtils.findeInHotbar(stack -> this.tauglich(stack, this.stelle));
      if (this.schnellturm.get()
         && mc.options.keyJump.isDown()
         && !mc.options.keyShift.isDown()
         && fund.found()
         && (this.tauschen.get() || fund.hand() != null)) {
         Vec3 tempo = this.player().getDeltaMovement();
         AABB kasten = this.player().getBoundingBox();
         boolean freiDarueber = !this.level().getBlockCollisions(this.player(), kasten.move(0.0, 1.0, 0.0)).iterator().hasNext();
         if (freiDarueber) {
            if (this.turmInBewegung.get() || !PlayerUtils.istInBewegung()) {
               tempo = new Vec3(tempo.x, this.turmTempo.get(), tempo.z);
            }

            this.player().setDeltaMovement(tempo);
         } else {
            this.player().setDeltaMovement(tempo.x, Math.ceil(this.player().getY()) - this.player().getY(), tempo.z);
            this.player().setOnGround(true);
         }
      }
   }

   public boolean tuermt() {
      FindItemResult fund = InvUtils.findeInHotbar(stack -> this.tauglich(stack, this.stelle));
      return this.isEnabled()
         && this.schnellturm.get()
         && mc.options.keyJump.isDown()
         && !mc.options.keyShift.isDown()
         && (this.turmInBewegung.get() || !PlayerUtils.istInBewegung())
         && fund.found()
         && (this.tauschen.get() || fund.hand() != null);
   }

   private boolean tauglich(ItemStack stack, BlockPos pos) {
      if (!(stack.getItem() instanceof BlockItem blockItem)) {
         return false;
      } else {
         Block var7 = blockItem.getBlock();
         String id = BuiltInRegistries.BLOCK.getKey(var7).toString();
         boolean drauf = this.bloecke.contains(id);
         if (this.listenArt.is("Weissliste") ? drauf : !drauf) {
            return !Block.isShapeFullBlock(var7.defaultBlockState().getCollisionShape(this.level(), pos))
               ? false
               : !(var7 instanceof FallingBlock) || !FallingBlock.isFree(this.level().getBlockState(pos));
         } else {
            return false;
         }
      }
   }

   private boolean setzen(BlockPos pos) {
      FindItemResult fund = InvUtils.findeInHotbar(stack -> this.tauglich(stack, pos));
      if (!fund.found()) {
         return false;
      } else {
         return fund.hand() == null && !this.tauschen.get() ? false : BlockUtils.setzen(pos, fund, this.drehen.get(), 50, this.schwingen.get(), true);
      }
   }
}
