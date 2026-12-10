package net.glowcube.client.module.combat;

import java.util.Random;
import net.glowcube.client.agent.PvpFreigabe;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.BlockUtils;
import net.glowcube.client.util.DamageUtils;
import net.glowcube.client.util.FindItemResult;
import net.glowcube.client.util.InvUtils;
import net.glowcube.client.util.PlayerUtils;
import net.glowcube.client.util.Rotations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class PvpPro extends Module {
   private final ModeSetting modus = this.register(new ModeSetting("Modus", "Wie gekaempft wird", "Schwert", "Schwert", "Axt", "Crystal"));
   private final ModeSetting zielWahl = this.register(
      new ModeSetting(
         "Ziel", "Erster Schlag: wen du zuerst schlaegst (Spieler oder Mob). Naechster: der naechste Spieler", "Erster Schlag", "Erster Schlag", "Naechster"
      )
   );
   private final NumberSetting reichweite = this.register(new NumberSetting("Reichweite", "Ab welchem Abstand geschlagen wird", 2.9, 2.5, 3.0, 0.05));
   private final NumberSetting zielTempo = this.register(
      new NumberSetting("Zielen-Tempo", "Wie schnell die Kamera dreht (Grad pro Tick, niedriger = menschlicher)", 22.0, 6.0, 60.0, 1.0)
   );
   private final BooleanSetting laufen = this.register(new BooleanSetting("Laufen", "Selbst auf den Gegner zu- und um ihn herumlaufen", true));
   private final BooleanSetting strafen = this.register(new BooleanSetting("Strafen", "Seitlich um den Gegner kreisen", true));
   private final BooleanSetting krits = this.register(new BooleanSetting("Kritische Treffer", "Aus dem Sprung schlagen (Schwert/Axt)", true));
   private final BooleanSetting schildBrechen = this.register(new BooleanSetting("Schild brechen", "Blockt der Gegner, kurz zur Axt wechseln", true));
   private final NumberSetting fehler = this.register(
      new NumberSetting("Menschliche Fehler", "Wie oft (in Prozent) er daneben schlaegt oder zoegert", 6.0, 0.0, 25.0, 1.0)
   );
   private final BooleanSetting essen = this.register(new BooleanSetting("Essen", "Bei Hunger essen", true));
   private final NumberSetting gappleLeben = this.register(
      new NumberSetting("Gapple ab Leben", "Goldenen Apfel essen, wenn das Leben darunter faellt (0 = nie)", 12.0, 0.0, 20.0, 1.0)
   );
   private final BooleanSetting totem = this.register(new BooleanSetting("Totem", "Ein Totem in der Nebenhand halten", true));
   private final NumberSetting rueckzug = this.register(
      new NumberSetting("Rueckzug ab Leben", "Zurueckweichen, wenn das Leben darunter faellt und nichts mehr zu essen da ist", 5.0, 0.0, 20.0, 1.0)
   );
   private final NumberSetting kristallMin = this.register(
      new NumberSetting("Kristall Mindestschaden", "Crystal: so viel Schaden muss ein Kristall dem Gegner mindestens machen", 6.0, 1.0, 20.0, 0.5)
   );
   private final NumberSetting kristallEigen = this.register(
      new NumberSetting("Kristall max. Eigenschaden", "Crystal: hoechstens so viel Schaden darf er dir machen", 7.0, 0.0, 20.0, 0.5)
   );
   private final BooleanSetting obsidian = this.register(
      new BooleanSetting("Obsidian setzen", "Crystal: Obsidian neben den Gegner setzen, wenn keins da ist", true)
   );
   private final Random zufall = new Random();
   private LivingEntity ziel;
   private Vec3 trefferVersatz = Vec3.ZERO;
   private int versatzAlter;
   private int aktionPause;
   private float cooldownSchwelle = 0.95F;
   private boolean springtFuerKrit;
   private int strafeRichtung = 1;
   private int strafeWechsel;
   private boolean isst;
   private int essTicks;
   private boolean steuert;

   public PvpPro() {
      super("PvP Pro", "Kaempft fuer dich gegen einen Spieler - Schwert, Axt oder Crystal", Category.COMBAT);
   }

   @Override
   public void onEnable() {
      this.ziel = null;
      this.isst = false;
      if (this.inGame() && !PvpFreigabe.erlaubt()) {
         Netz.nachricht(Component.literal("[PvP Pro] Nur in deiner eigenen Welt oder auf Servern, die es freigeben (GlowCube-Plugin, pvp-pro-erlaubt)."), false);
         this.setEnabledSilently(false);
      } else {
         if (this.inGame()) {
            Netz.nachricht(
               Component.literal(
                  this.zielWahl.is("Erster Schlag")
                     ? "[PvP Pro] Bereit - schlag den Spieler oder Mob, gegen den ich kaempfen soll."
                     : "[PvP Pro] Bereit - ich nehme den naechsten Spieler."
               ),
               false
            );
         }
      }
   }

   @Override
   public void onDisable() {
      this.tastenLos();
      if (this.isst) {
         mc.options.keyUse.setDown(false);
         this.isst = false;
      }

      this.ziel = null;
   }

   @Override
   public boolean onEntityAttack(Entity getroffen) {
      if (this.ziel == null && getroffen instanceof LivingEntity lebend && lebend != this.player() && !(lebend instanceof ArmorStand)) {
         this.ziel = lebend;
         Netz.nachricht(Component.literal("[PvP Pro] Ziel: " + lebend.getName().getString()), false);
      }

      return false;
   }

   @Override
   public String hudSuffix() {
      return this.ziel == null ? null : this.ziel.getName().getString() + " " + Math.round(PlayerUtils.lebenGesamt(this.ziel));
   }

   @Override
   public void onTick() {
      if (this.inGame() && Netz.bildschirm() == null) {
         if (!PvpFreigabe.erlaubt()) {
            this.setEnabled(false);
         } else {
            if (this.aktionPause > 0) {
               this.aktionPause--;
            }

            this.zielPflegen();
            if (this.totem.get()) {
               this.totemHalten();
            }

            if (!this.essenPflegen()) {
               if (this.ziel == null) {
                  this.tastenLos();
               } else {
                  Vec3 punkt = this.trefferPunkt();
                  double abstand = this.player().distanceTo(this.ziel);
                  boolean crystal = this.modus.is("Crystal");
                  if (PlayerUtils.lebenGesamt(this.player()) <= this.rueckzug.get() && !this.hatGapple()) {
                     this.zielen(punkt);
                     this.bewegen(abstand, 8.0, 12.0);
                  } else {
                     if (crystal) {
                        if (!this.kristallKampf()) {
                           this.zielen(punkt);
                        }

                        if (this.laufen.get()) {
                           this.bewegen(abstand, 3.2, 4.6);
                        }
                     } else {
                        this.zielen(punkt);
                        if (this.laufen.get()) {
                           this.bewegen(abstand, this.reichweite.get() - 0.6, this.reichweite.get() - 0.1);
                        }

                        this.nahkampf(abstand);
                     }
                  }
               }
            }
         }
      }
   }

   private void zielPflegen() {
      if (this.ziel != null
         && (!this.ziel.isAlive() || this.ziel.isRemoved() || this.ziel.level() != this.level() || this.player().distanceTo(this.ziel) > 48.0F)) {
         Netz.nachricht(Component.literal("[PvP Pro] " + this.ziel.getName().getString() + (this.ziel.isAlive() ? " ist weg." : " ist besiegt.")), false);
         this.ziel = null;
         this.tastenLos();
      }

      if (this.ziel == null && this.zielWahl.is("Naechster")) {
         Player bester = null;
         double besterAbstand = 256.0;

         for (Player p : this.level().players()) {
            if (p != this.player() && p.isAlive() && !p.isSpectator() && !p.isCreative()) {
               double d = p.distanceToSqr(this.player());
               if (d < besterAbstand) {
                  besterAbstand = d;
                  bester = p;
               }
            }
         }

         this.ziel = bester;
      }
   }

   private Vec3 trefferPunkt() {
      if (--this.versatzAlter <= 0) {
         this.versatzAlter = 20 + this.zufall.nextInt(25);
         this.trefferVersatz = new Vec3(
            (this.zufall.nextDouble() - 0.5) * 0.35, this.ziel.getBbHeight() * (0.55 + this.zufall.nextDouble() * 0.3), (this.zufall.nextDouble() - 0.5) * 0.35
         );
      }

      return this.ziel.position().add(this.trefferVersatz);
   }

   private boolean zielen(Vec3 punkt) {
      float gier = this.player().getYRot();
      float neigung = this.player().getXRot();
      float dGier = Mth.wrapDegrees((float)(Rotations.getYaw(punkt) - gier));
      float dNeigung = (float)(Rotations.getPitch(punkt) - neigung);
      float max = (float)(this.zielTempo.get() * (0.75 + this.zufall.nextDouble() * 0.5));
      float schrittGier = Math.clamp(dGier * 0.45F, -max, max) + (float)((this.zufall.nextDouble() - 0.5) * 0.5);
      float schrittNeigung = Math.clamp(dNeigung * 0.45F, -max, max) + (float)((this.zufall.nextDouble() - 0.5) * 0.3);
      this.player().setYRot(gier + schrittGier);
      this.player().setXRot(Math.clamp(neigung + schrittNeigung, -90.0F, 90.0F));
      return Math.abs(dGier) < 6.0F && Math.abs(dNeigung) < 6.0F;
   }

   private void nahkampf(double abstand) {
      boolean axt = this.modus.is("Axt") || this.schildBrechen.get() && this.ziel.isBlocking();
      this.waffeNehmen(axt);
      boolean imFadenkreuz = mc.hitResult instanceof EntityHitResult e && e.getEntity() == this.ziel;
      boolean bereit = this.player().getAttackStrengthScale(0.5F) >= this.cooldownSchwelle;
      if (bereit && !(abstand > this.reichweite.get() + 0.3) && this.aktionPause <= 0) {
         if (this.krits.get() && this.player().onGround() && !this.player().isInWater() && !this.springtFuerKrit) {
            mc.options.keyJump.setDown(true);
            this.springtFuerKrit = true;
         } else {
            if (this.springtFuerKrit) {
               mc.options.keyJump.setDown(false);
               if (this.player().onGround() || this.player().getDeltaMovement().y > -0.05) {
                  return;
               }

               this.springtFuerKrit = false;
            }

            if (imFadenkreuz && !(abstand > this.reichweite.get())) {
               if (this.zufall.nextInt(100) < this.fehler.getInt()) {
                  Netz.schwingen(InteractionHand.MAIN_HAND);
                  this.aktionPause = 2 + this.zufall.nextInt(4);
               } else {
                  mc.gameMode.attack(this.player(), this.ziel);
                  Netz.schwingen(InteractionHand.MAIN_HAND);
                  this.cooldownSchwelle = 0.9F + this.zufall.nextFloat() * 0.1F;
                  this.aktionPause = this.zufall.nextInt(3);
               }
            }
         }
      }
   }

   private void waffeNehmen(boolean axt) {
      FindItemResult fund = InvUtils.findeInHotbar(s -> axt ? s.is(ItemTags.AXES) : s.is(ItemTags.SWORDS));
      if (!fund.found() && axt) {
         fund = InvUtils.findeInHotbar(s -> s.is(ItemTags.SWORDS));
      }

      if (fund.found() && fund.isHotbar() && this.player().getInventory().getSelectedSlot() != fund.slot()) {
         InvUtils.tausche(fund.slot(), false);
      }
   }

   private boolean kristallKampf() {
      EndCrystal kristall = this.besterKristall();
      if (kristall != null) {
         boolean drauf = this.zielen(kristall.position().add(0.0, 0.6, 0.0));
         if (drauf && this.aktionPause == 0 && mc.hitResult instanceof EntityHitResult e && e.getEntity() == kristall) {
            mc.gameMode.attack(this.player(), kristall);
            Netz.schwingen(InteractionHand.MAIN_HAND);
            this.aktionPause = 2 + this.zufall.nextInt(3);
         }

         return true;
      } else {
         FindItemResult kristalle = InvUtils.findeInHotbar(Items.END_CRYSTAL);
         if (!kristalle.found()) {
            return false;
         } else {
            BlockPos basis = this.besteBasis();
            if (basis != null) {
               Vec3 oben = Vec3.atCenterOf(basis).add(0.0, 0.5, 0.0);
               boolean drauf = this.zielen(oben);
               if (drauf && this.aktionPause == 0 && mc.hitResult instanceof BlockHitResult b && b.getType() == Type.BLOCK && b.getBlockPos().equals(basis)) {
                  InvUtils.tausche(kristalle.slot(), false);
                  BlockUtils.benutzen(new BlockHitResult(oben, Direction.UP, basis, false), InteractionHand.MAIN_HAND, true);
                  this.aktionPause = 2 + this.zufall.nextInt(3);
               }

               return true;
            } else {
               if (this.obsidian.get()) {
                  FindItemResult obsi = InvUtils.findeInHotbar(Items.OBSIDIAN);
                  BlockPos platz = this.obsidianPlatz();
                  if (obsi.found() && platz != null) {
                     boolean drauf = this.zielen(Vec3.atCenterOf(platz.below()).add(0.0, 0.5, 0.0));
                     if (drauf && this.aktionPause == 0) {
                        BlockUtils.setzen(platz, obsi, false, 50, true, true);
                        this.aktionPause = 3 + this.zufall.nextInt(3);
                     }

                     return true;
                  }
               }

               return false;
            }
         }
      }
   }

   private EndCrystal besterKristall() {
      EndCrystal bester = null;
      float besterSchaden = 0.0F;
      AABB box = this.player().getBoundingBox().inflate(5.0);

      for (EndCrystal k : this.level().getEntitiesOfClass(EndCrystal.class, box, Entity::isAlive)) {
         if (!(this.player().getEyePosition().distanceTo(k.position().add(0.0, 0.6, 0.0)) > 4.5)) {
            float anZiel = DamageUtils.kristallSchaden(this.ziel, k.position());
            if (!(anZiel < this.kristallMin.get()) && this.sicherFuerMich(k.position()) && anZiel > besterSchaden) {
               besterSchaden = anZiel;
               bester = k;
            }
         }
      }

      return bester;
   }

   private BlockPos besteBasis() {
      BlockPos mitte = this.ziel.blockPosition();
      BlockPos beste = null;
      float besterSchaden = 0.0F;

      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -3; dz <= 3; dz++) {
            for (int dy = -2; dy <= 1; dy++) {
               BlockPos b = mitte.offset(dx, dy, dz);
               BlockState s = this.level().getBlockState(b);
               if ((s.is(Blocks.OBSIDIAN) || s.is(Blocks.BEDROCK))
                  && this.level().getBlockState(b.above()).isAir()
                  && this.level().getBlockState(b.above(2)).isAir()) {
                  Vec3 oben = Vec3.atCenterOf(b).add(0.0, 0.5, 0.0);
                  if (!(this.player().getEyePosition().distanceTo(oben) > 4.5)) {
                     AABB platz = new AABB(b.above()).expandTowards(0.0, 1.0, 0.0);
                     if (this.level().getEntitiesOfClass(Entity.class, platz, Entity::isAlive).isEmpty()) {
                        Vec3 explosion = Vec3.atBottomCenterOf(b.above());
                        float anZiel = DamageUtils.kristallSchaden(this.ziel, explosion);
                        if (!(anZiel < this.kristallMin.get()) && this.sicherFuerMich(explosion) && anZiel > besterSchaden) {
                           besterSchaden = anZiel;
                           beste = b;
                        }
                     }
                  }
               }
            }
         }
      }

      return beste;
   }

   private BlockPos obsidianPlatz() {
      BlockPos fuesse = this.ziel.blockPosition();
      BlockPos bester = null;
      double besterAbstand = Double.MAX_VALUE;

      for (Direction d : Plane.HORIZONTAL) {
         for (int weite = 1; weite <= 2; weite++) {
            BlockPos p = fuesse.relative(d, weite);
            if (BlockUtils.kannSetzen(p)
               && this.level().getBlockState(p.above()).isAir()
               && this.level().getBlockState(p.above(2)).isAir()
               && !this.level().getBlockState(p.below()).isAir()) {
               double abstand = this.player().getEyePosition().distanceTo(Vec3.atCenterOf(p));
               if (!(abstand > 4.5) && this.sicherFuerMich(Vec3.atBottomCenterOf(p.above())) && abstand < besterAbstand) {
                  besterAbstand = abstand;
                  bester = p;
               }
            }
         }
      }

      return bester;
   }

   private boolean sicherFuerMich(Vec3 explosion) {
      float eigen = DamageUtils.kristallSchaden(this.player(), explosion);
      return eigen <= this.kristallEigen.get() && eigen < PlayerUtils.lebenGesamt(this.player()) - 2.0F;
   }

   private void bewegen(double abstand, double nah, double fern) {
      this.steuert = true;
      boolean vor = abstand > fern;
      boolean zurueck = abstand < nah;
      mc.options.keyUp.setDown(vor);
      mc.options.keyDown.setDown(zurueck);
      mc.options.keySprint.setDown(vor);
      if (this.strafen.get() && abstand < 7.0) {
         if (--this.strafeWechsel <= 0) {
            this.strafeWechsel = 15 + this.zufall.nextInt(30);
            this.strafeRichtung = this.zufall.nextBoolean() ? 1 : -1;
         }

         mc.options.keyLeft.setDown(this.strafeRichtung < 0);
         mc.options.keyRight.setDown(this.strafeRichtung > 0);
      } else {
         mc.options.keyLeft.setDown(false);
         mc.options.keyRight.setDown(false);
      }

      if (this.player().horizontalCollision && this.player().onGround() && !this.springtFuerKrit) {
         mc.options.keyJump.setDown(true);
      } else if (!this.springtFuerKrit) {
         mc.options.keyJump.setDown(false);
      }
   }

   private void tastenLos() {
      if (this.steuert) {
         this.steuert = false;
         this.springtFuerKrit = false;
         mc.options.keyUp.setDown(false);
         mc.options.keyDown.setDown(false);
         mc.options.keyLeft.setDown(false);
         mc.options.keyRight.setDown(false);
         mc.options.keySprint.setDown(false);
         mc.options.keyJump.setDown(false);
      }
   }

   private void totemHalten() {
      if (!this.player().getOffhandItem().is(Items.TOTEM_OF_UNDYING) && !this.isst) {
         FindItemResult fund = InvUtils.finde(Items.TOTEM_OF_UNDYING);
         if (fund.found() && this.aktionPause == 0) {
            InvUtils.verschieben().von(fund.slot()).nachNebenhand();
            this.aktionPause = 2;
         }
      }
   }

   private boolean hatGapple() {
      return InvUtils.findeInHotbar(s -> s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE)).found();
   }

   private boolean essenPflegen() {
      if (this.isst) {
         this.essTicks++;
         boolean fertig = this.essTicks > 45 && !this.player().isUsingItem() || this.essTicks > 80;
         if (fertig) {
            mc.options.keyUse.setDown(false);
            this.isst = false;
            return false;
         } else {
            mc.options.keyUse.setDown(true);
            if (this.ziel != null) {
               this.zielen(this.trefferPunkt());
               if (this.laufen.get()) {
                  this.bewegen(this.player().distanceTo(this.ziel), 6.0, 12.0);
               }
            }

            return true;
         }
      } else {
         float leben = PlayerUtils.lebenGesamt(this.player());
         if (this.gappleLeben.get() > 0.0 && leben <= this.gappleLeben.get() && this.player().getAbsorptionAmount() <= 0.0F) {
            FindItemResult apfel = InvUtils.findeInHotbar(s -> s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE));
            if (apfel.found()) {
               return this.essenAnfangen(apfel.slot());
            }
         }

         boolean hungrig = this.player().getFoodData().getFoodLevel() <= 14;
         boolean ruhig = this.ziel == null || this.player().distanceTo(this.ziel) > 6.0F;
         if (this.essen.get() && hungrig && ruhig) {
            FindItemResult futter = InvUtils.findeInHotbar(
               s -> s.has(DataComponents.FOOD)
                  && !s.is(Items.GOLDEN_APPLE)
                  && !s.is(Items.ENCHANTED_GOLDEN_APPLE)
                  && !s.is(Items.ROTTEN_FLESH)
                  && !s.is(Items.SPIDER_EYE)
                  && !s.is(Items.POISONOUS_POTATO)
                  && !s.is(Items.PUFFERFISH)
                  && !s.is(Items.CHORUS_FRUIT)
            );
            if (futter.found()) {
               return this.essenAnfangen(futter.slot());
            }
         }

         return false;
      }
   }

   private boolean essenAnfangen(int platz) {
      if (!InvUtils.tausche(platz, false)) {
         return false;
      } else {
         ItemStack hand = this.player().getInventory().getItem(platz);
         if (hand.isEmpty()) {
            return false;
         } else {
            mc.options.keyUse.setDown(true);
            this.isst = true;
            this.essTicks = 0;
            return true;
         }
      }
   }
}
