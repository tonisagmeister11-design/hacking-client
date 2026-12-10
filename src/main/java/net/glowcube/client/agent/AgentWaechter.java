package net.glowcube.client.agent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class AgentWaechter implements AgentArbeiter {
   private static final double UMKREIS = 16.0;
   private static final double REICHWEITE = 3.0;
   private static final int ANGRIFF_PAUSE = 12;
   private final UUID besitzer;
   private final Auftrag auftrag;
   private final int nummer;
   private final boolean jaeger;
   private final String ruestung;
   private final float schaden;
   private AgentWerte werte;
   private ServerLevel welt;
   private Mannequin koerper;
   private BlockPos fuesse;
   private final ChunkHalter chunks = new ChunkHalter();
   private LivingEntity ziel;
   private int angriffPause;
   private int suchPause;
   private boolean schuetzen;
   private int kills;
   private boolean fertig;
   private final SimpleContainer lager = new SimpleContainer(27);
   private BlockPos beuteOrt;
   private int beuteTicks;
   private boolean abliefern;
   private int wurfPause;
   private int geliefert;
   private List<BlockPos> pfad;
   private int pfadIndex;
   private int planAlter;
   private Vec3 bewegVon;
   private Vec3 bewegNach;
   private int bewegTick;
   private int bewegDauer;
   private int ticks;
   private static final double JAGD_UMKREIS = 24.0;

   private AgentWaechter(UUID besitzer, Auftrag auftrag, int nummer, String ruestung, AgentWerte werte) {
      this.besitzer = besitzer;
      this.auftrag = auftrag;
      this.nummer = nummer;
      this.jaeger = auftrag == Auftrag.JAEGER;
      this.ruestung = ruestung;
      this.werte = werte;
      float var10001;
      if (this.jaeger) {
         var10001 = 8.0F;
      } else {
         switch (ruestung) {
            case "Eisen":
               var10001 = 8.0F;
               break;
            case "Netherite":
               var10001 = 12.0F;
               break;
            default:
               var10001 = 10.0F;
         }
      }

      this.schaden = var10001;
   }

   static AgentWaechter erschaffen(ServerPlayer spieler, Auftrag auftrag, int nummer, String art, AgentWerte werte) {
      AgentWaechter w = new AgentWaechter(spieler.getUUID(), auftrag, nummer, art, werte);
      ServerLevel welt = spieler.level();
      if (!w.koerperBauen(welt, Agent.sichererPlatzBei(welt, spieler.blockPosition(), nummer))) {
         return null;
      } else {
         w.effekt(ParticleTypes.PORTAL, 40);
         return w;
      }
   }

   private boolean koerperBauen(ServerLevel neueWelt, BlockPos platz) {
      Mannequin neu = AgentFassung.mannequin(neueWelt);
      if (neu == null) {
         return false;
      } else {
         neu.snapTo(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5, 0.0F, 0.0F);
         neu.setNoGravity(true);
         AgentFassung.unverwundbar(neu);
         neu.setCustomNameVisible(true);
         neu.setGlowingTag(this.werte.leuchten());
         this.ausruesten(neu);
         if (!neueWelt.addFreshEntity(neu)) {
            return false;
         } else {
            if (this.koerper != null && !this.koerper.isRemoved()) {
               this.koerper.discard();
            }

            this.welt = neueWelt;
            this.koerper = neu;
            this.fuesse = platz;
            this.pfad = null;
            this.bewegNach = null;
            this.namenAktualisieren();
            this.chunks.halten(this.welt, this.fuesse, 1);
            return true;
         }
      }
   }

   private void ausruesten(Mannequin k) {
      if (this.jaeger) {
         k.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
         k.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
         k.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
         k.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
         k.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
      } else {
         String var2 = this.ruestung;
         switch (var2) {
            case "Eisen":
               k.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
               k.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
               k.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
               k.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
               k.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
               break;
            case "Netherite":
               k.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
               k.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
               k.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
               k.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
               k.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
               break;
            default:
               k.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
               k.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
               k.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
               k.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
               k.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
         }
      }
   }

   @Override
   public UUID besitzer() {
      return this.besitzer;
   }

   @Override
   public Auftrag auftrag() {
      return this.auftrag;
   }

   @Override
   public int nummer() {
      return this.nummer;
   }

   @Override
   public String titel() {
      return this.auftrag.anzeigename() + " #" + this.nummer + " (" + this.ruestung + ")";
   }

   @Override
   public Entity koerper() {
      return this.koerper;
   }

   @Override
   public String zustandText() {
      if (this.abliefern) {
         return "bringt die Beute";
      } else if (this.schuetzen) {
         return "beschuetzt dich";
      } else {
         return this.ziel != null ? (this.jaeger ? "jagt" : "kaempft") : (this.jaeger ? "sucht Tiere" : "wacht");
      }
   }

   @Override
   public int beute() {
      return this.jaeger ? AgentKiste.anzahl(this.lager) : this.kills;
   }

   @Override
   public boolean beimZurueckkehren() {
      return this.fertig || this.abliefern;
   }

   @Override
   public boolean fertig() {
      return this.fertig;
   }

   @Override
   public void zurueckrufen() {
      if (this.jaeger && AgentKiste.anzahl(this.lager) > 0 && this.koerper != null && !this.koerper.isRemoved()) {
         this.abliefern = true;
         this.ziel = null;
      } else {
         if (this.koerper != null && !this.koerper.isRemoved()) {
            this.effekt(ParticleTypes.POOF, 20);
         }

         this.fertig = true;
      }
   }

   @Override
   public void einstellen(AgentWerte neu) {
      this.werte = neu;
      if (this.koerper != null) {
         this.koerper.setGlowingTag(neu.leuchten());
      }
   }

   @Override
   public void notfallUebergabe(MinecraftServer server) {
      ServerPlayer spieler = server.getPlayerList().getPlayer(this.besitzer);

      for (int i = 0; i < this.lager.getContainerSize(); i++) {
         ItemStack stapel = this.lager.getItem(i);
         if (!stapel.isEmpty()) {
            this.lager.setItem(i, ItemStack.EMPTY);
            if ((spieler == null || !spieler.getInventory().add(stapel) || !stapel.isEmpty()) && spieler != null) {
               spieler.level().addFreshEntity(new ItemEntity(spieler.level(), spieler.getX(), spieler.getY() + 0.5, spieler.getZ(), stapel));
            }
         }
      }

      this.fertig = true;
   }

   @Override
   public void aufraeumen() {
      this.chunks.freigeben();
      if (this.koerper != null && !this.koerper.isRemoved()) {
         this.koerper.discard();
      }
   }

   @Override
   public void tick(MinecraftServer server) {
      if (!this.fertig) {
         this.ticks++;
         if (this.koerper != null && !this.koerper.isRemoved()) {
            ServerPlayer spieler = server.getPlayerList().getPlayer(this.besitzer);
            if (spieler != null && spieler.isAlive()) {
               if (this.ticks % 20 == 0) {
                  this.namenAktualisieren();
                  this.chunks.halten(this.welt, this.fuesse, 1);
               }

               if (this.angriffPause > 0) {
                  this.angriffPause--;
               }

               if (spieler.level() == this.welt && !(this.koerper.distanceToSqr(spieler) > 1024.0)) {
                  float leben = spieler.getHealth();
                  if (!this.jaeger && !this.schuetzen && leben <= 2.0F) {
                     this.schuetzen = true;
                     this.ziel = null;
                     this.pfad = null;
                     AgentWelt.melden(spieler, ChatFormatting.RED, "Guardian: Du bist fast tot - ich bleibe bei dir!");
                  } else if (this.schuetzen && leben >= 6.0F) {
                     this.schuetzen = false;
                  }

                  if (this.bewegNach != null) {
                     this.bewegen();
                  }

                  if (this.jaeger) {
                     if (this.abliefern) {
                        this.abliefern(spieler);
                        return;
                     }

                     this.beuteEinsammeln();
                     if (this.lagerVoll()) {
                        this.lagerLeeren(spieler);
                        return;
                     }
                  }

                  if (--this.suchPause <= 0 || this.ziel == null || !this.ziel.isAlive() || this.ziel.isRemoved()) {
                     this.suchPause = 5;
                     this.ziel = this.jaeger ? this.tierWaehlen(spieler) : this.zielWaehlen(spieler);
                  }

                  if (this.ziel != null) {
                     this.kaempfen(spieler);
                  } else {
                     this.folgen(spieler);
                  }
               } else {
                  this.teleportieren(spieler);
               }
            }
         } else {
            this.fertig = true;
         }
      }
   }

   private LivingEntity zielWaehlen(ServerPlayer spieler) {
      double umkreis = this.schuetzen ? 4.0 : 16.0;
      AABB box = spieler.getBoundingBox().inflate(umkreis);
      LivingEntity angreifer = spieler.getLastHurtByMob();
      boolean frisch = angreifer != null && spieler.tickCount - spieler.getLastHurtByMobTimestamp() < 100;
      List<LivingEntity> kandidaten = this.welt
         .getEntitiesOfClass(
            LivingEntity.class,
            box,
            ex -> ex.isAlive()
               && ex != spieler
               && ex != this.koerper
               && !(ex instanceof Mannequin)
               && (
                  ex instanceof Enemy
                     || ex instanceof Mob m && m.getTarget() == spieler
                     || frisch && ex == angreifer && !(ex instanceof Player p && p.isCreative())
               )
         );
      LivingEntity bester = null;
      double besterAbstand = Double.MAX_VALUE;

      for (LivingEntity e : kandidaten) {
         double d = e.distanceToSqr(spieler);
         if (d < besterAbstand) {
            besterAbstand = d;
            bester = e;
         }
      }

      return bester;
   }

   private boolean passt(LivingEntity e) {
      String t = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
      String var3 = this.ruestung;

      return switch (var3) {
         case "Kuh" -> t.equals("cow");
         case "Schwein" -> t.equals("pig");
         case "Schaf" -> t.equals("sheep");
         case "Huhn" -> t.equals("chicken");
         case "Kaninchen" -> t.equals("rabbit");
         default -> t.equals("cow") || t.equals("pig") || t.equals("sheep") || t.equals("chicken") || t.equals("rabbit");
      };
   }

   private LivingEntity tierWaehlen(ServerPlayer spieler) {
      AABB box = spieler.getBoundingBox().inflate(24.0);
      List<LivingEntity> tiere = this.welt
         .getEntitiesOfClass(LivingEntity.class, box, ex -> ex.isAlive() && !ex.isBaby() && !ex.hasCustomName() && this.passt(ex));
      Map<EntityType<?>, Integer> anzahl = new HashMap<>();

      for (LivingEntity e : tiere) {
         anzahl.merge(e.getType(), 1, Integer::sum);
      }

      int uebrig = Math.max(0, this.werte.zahl());
      LivingEntity bester = null;
      double besterAbstand = Double.MAX_VALUE;

      for (LivingEntity e : tiere) {
         if (anzahl.get(e.getType()) > uebrig) {
            double d = e.distanceToSqr(this.koerper);
            if (d < besterAbstand) {
               besterAbstand = d;
               bester = e;
            }
         }
      }

      return bester;
   }

   private void beuteEinsammeln() {
      if (this.beuteOrt != null && --this.beuteTicks >= 0 && this.beuteTicks % 5 == 0) {
         AABB box = new AABB(
               this.beuteOrt.getX(), this.beuteOrt.getY(), this.beuteOrt.getZ(), this.beuteOrt.getX() + 1, this.beuteOrt.getY() + 1, this.beuteOrt.getZ() + 1
            )
            .inflate(3.0);

         for (ItemEntity item : this.welt.getEntitiesOfClass(ItemEntity.class, box, i -> i.isAlive())) {
            ItemStack rest = this.lager.addItem(item.getItem().copy());
            if (rest.isEmpty()) {
               item.discard();
            } else {
               item.setItem(rest);
            }
         }

         if (this.beuteTicks <= 0) {
            this.beuteOrt = null;
         }
      }
   }

   private boolean lagerVoll() {
      for (int i = 0; i < this.lager.getContainerSize(); i++) {
         if (this.lager.getItem(i).isEmpty()) {
            return false;
         }
      }

      return true;
   }

   private void lagerLeeren(ServerPlayer spieler) {
      AgentWelt.WeltOrt kiste = AgentWelt.kiste(this.besitzer);
      if (kiste != null && AgentKiste.istKiste(kiste.welt(), kiste.pos())) {
         BlockPos zurueck = this.fuesse;
         ServerLevel zurueckWelt = this.welt;
         this.springen(kiste.welt(), Agent.sichererPlatzBei(kiste.welt(), kiste.pos()));
         int bewegt = AgentKiste.einlagern(this.welt, kiste.pos(), this.lager, x -> false);
         if (bewegt > 0) {
            this.geliefert += bewegt;
            this.welt.playSound(null, kiste.pos(), SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.6F, 1.0F);
         }

         this.springen(zurueckWelt, zurueck);
         if (this.lagerVoll()) {
            AgentWelt.melden(spieler, ChatFormatting.YELLOW, this.titel() + ": Die Sammelkiste ist voll - hier, fang!");
            this.abliefern = true;
         }
      } else {
         AgentWelt.melden(spieler, ChatFormatting.YELLOW, this.titel() + ": Mein Beutel ist voll - hier, fang!");
         this.abliefern = true;
      }
   }

   private void abliefern(ServerPlayer spieler) {
      this.anschauen(spieler.getEyePosition());
      if (this.koerper.distanceToSqr(spieler) > 25.0) {
         if (this.bewegNach == null) {
            this.laufenZu(spieler.blockPosition(), 2);
         }
      } else if (this.wurfPause-- <= 0) {
         this.wurfPause = 3;

         for (int i = 0; i < this.lager.getContainerSize(); i++) {
            ItemStack stapel = this.lager.getItem(i);
            if (!stapel.isEmpty()) {
               this.lager.setItem(i, ItemStack.EMPTY);
               Vec3 von = this.koerper.getEyePosition().subtract(0.0, 0.3, 0.0);
               Vec3 zum = spieler.getEyePosition().subtract(von);
               Vec3 schwung = zum.normalize().scale(Math.min(0.45, 0.12 * zum.length())).add(0.0, 0.18, 0.0);
               ItemEntity wurf = new ItemEntity(this.welt, von.x, von.y, von.z, stapel, schwung.x, schwung.y, schwung.z);
               wurf.setPickUpDelay(8);
               this.welt.addFreshEntity(wurf);
               AgentFassung.schwingen(this.koerper);
               this.geliefert = this.geliefert + stapel.getCount();
               return;
            }
         }

         this.abliefern = false;
         AgentWelt.melden(spieler, ChatFormatting.GREEN, this.titel() + " hat dir " + this.geliefert + " Items gebracht (" + this.kills + " Tiere erlegt).");
         this.effekt(ParticleTypes.POOF, 20);
         this.fertig = true;
      }
   }

   private void springen(ServerLevel zielWelt, BlockPos platz) {
      this.effekt(ParticleTypes.PORTAL, 20);
      if (zielWelt == this.welt) {
         this.koerper.snapTo(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5, this.koerper.getYRot(), 0.0F);
         this.fuesse = platz;
         this.pfad = null;
         this.bewegNach = null;
      } else {
         this.koerperBauen(zielWelt, platz);
      }

      this.effekt(ParticleTypes.PORTAL, 20);
   }

   private void kaempfen(ServerPlayer spieler) {
      double grenze = (this.jaeger ? 24.0 : 16.0) + 6.0;
      if (this.ziel.distanceToSqr(spieler) > grenze * grenze) {
         this.ziel = null;
      } else {
         this.anschauen(this.ziel.getEyePosition());
         double abstand = this.koerper.distanceTo(this.ziel);
         if (abstand <= 3.0) {
            if (this.angriffPause == 0) {
               this.zuschlagen();
            }
         } else {
            if (this.bewegNach == null) {
               this.laufenZu(this.ziel.blockPosition(), 1);
            }
         }
      }
   }

   private void zuschlagen() {
      AgentFassung.schwingen(this.koerper);
      boolean getroffen = this.ziel.hurtServer(this.welt, this.welt.damageSources().mobAttack(this.koerper), this.schaden);
      if (getroffen) {
         double dx = this.koerper.getX() - this.ziel.getX();
         double dz = this.koerper.getZ() - this.ziel.getZ();
         AgentFassung.rueckstoss(this.ziel, this.koerper, this.welt, dx, dz);
         this.welt.playSound(null, this.ziel.getX(), this.ziel.getY(), this.ziel.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0F, 1.0F);
         if (!this.ziel.isAlive()) {
            this.kills++;
            if (this.jaeger) {
               this.beuteOrt = this.ziel.blockPosition();
               this.beuteTicks = 40;
            }

            this.ziel = null;
         }
      }

      this.angriffPause = 12;
   }

   private BlockPos platzBei(ServerPlayer spieler) {
      int[] rang = AgentWelt.rang(this);
      if (rang[1] <= 1) {
         return spieler.blockPosition();
      } else {
         double winkel = (Math.PI * 2) * rang[0] / rang[1];
         int r = this.schuetzen ? 2 : 3;
         return spieler.blockPosition().offset((int)Math.round(Math.cos(winkel) * r), 0, (int)Math.round(Math.sin(winkel) * r));
      }
   }

   private void folgen(ServerPlayer spieler) {
      boolean formation = AgentWelt.rang(this)[1] > 1;
      BlockPos platz = this.platzBei(spieler);
      double abstand = Math.sqrt(this.fuesse.distSqr(platz));
      if (abstand <= (formation ? 1.2 : (this.schuetzen ? 1.5 : 3.0))) {
         this.pfad = null;
         if (this.bewegNach == null) {
            this.anschauen(spieler.getEyePosition());
         }
      } else {
         if (this.bewegNach == null) {
            this.laufenZu(platz, formation ? 1 : (this.schuetzen ? 1 : 2));
         }
      }
   }

   private void laufenZu(BlockPos zielPos, int nah) {
      if (this.pfad == null || this.pfadIndex >= this.pfad.size() || ++this.planAlter > 10) {
         this.planAlter = 0;
         AgentPfad suche = new AgentPfad(this.welt, false, false);
         this.pfad = suche.suchen(this.fuesse, n -> n.distManhattan(zielPos) <= nah, zielPos, 2500, 40);
         this.pfadIndex = 0;
         if (this.pfad == null || this.pfad.isEmpty()) {
            this.pfad = null;
            return;
         }
      }

      BlockPos nach = this.pfad.get(this.pfadIndex);
      if (AgentBloecke.frei(this.welt, nach, this.welt.getBlockState(nach))
         && AgentBloecke.frei(this.welt, nach.above(), this.welt.getBlockState(nach.above()))) {
         this.pfadIndex++;
         int basis = (int)Math.max(1L, Math.round(3.0 / Math.max(1.0, this.werte.tempo())));
         this.bewegVon = this.koerper.position();
         this.bewegNach = Vec3.atBottomCenterOf(nach);
         this.bewegTick = 0;
         this.bewegDauer = basis;
         Vec3 d = this.bewegNach.subtract(this.bewegVon);
         if (d.horizontalDistanceSqr() > 0.01 && this.ziel == null) {
            float gier = (float)(Mth.atan2(d.z, d.x) * 180.0F / (float)Math.PI) - 90.0F;
            this.ausrichten(gier, 0.0F);
         }

         this.fuesse = nach;
      } else {
         this.pfad = null;
      }
   }

   private void bewegen() {
      this.bewegTick++;
      double t = Math.min(1.0, (double)this.bewegTick / this.bewegDauer);
      Vec3 p = this.bewegVon.lerp(this.bewegNach, t);
      this.koerper.snapTo(p.x, p.y, p.z, this.koerper.getYRot(), this.koerper.getXRot());
      if (t >= 1.0) {
         this.bewegNach = null;
      }
   }

   private void teleportieren(ServerPlayer spieler) {
      ServerLevel zielWelt = spieler.level();
      BlockPos platz = Agent.sichererPlatzBei(zielWelt, spieler.blockPosition(), this.nummer);
      this.effekt(ParticleTypes.PORTAL, 30);
      this.ziel = null;
      if (zielWelt == this.welt) {
         this.koerper.snapTo(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5, this.koerper.getYRot(), 0.0F);
         this.fuesse = platz;
         this.pfad = null;
         this.bewegNach = null;
      } else if (!this.koerperBauen(zielWelt, platz)) {
         return;
      }

      this.effekt(ParticleTypes.PORTAL, 30);
      this.welt.playSound(null, platz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.8F, 1.2F);
   }

   private void ausrichten(float gier, float neigung) {
      this.koerper.setYRot(gier);
      this.koerper.setXRot(neigung);
      this.koerper.setYHeadRot(gier);
      this.koerper.setYBodyRot(gier);
   }

   private void anschauen(Vec3 punkt) {
      Vec3 auge = this.koerper.getEyePosition();
      Vec3 d = punkt.subtract(auge);
      float gier = (float)(Mth.atan2(d.z, d.x) * 180.0F / (float)Math.PI) - 90.0F;
      float neigung = (float)(-(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0F / (float)Math.PI));
      this.ausrichten(gier, neigung);
   }

   private void namenAktualisieren() {
      String text = this.titel() + (this.kills > 0 ? " · " + this.kills + (this.jaeger ? " erlegt" : " besiegt") : "") + (this.schuetzen ? " ❤" : "");
      this.koerper.setCustomName(Component.literal(text).withStyle(this.schuetzen ? ChatFormatting.RED : ChatFormatting.GOLD));
   }

   private void effekt(SimpleParticleType art, int anzahl) {
      if (this.koerper != null) {
         this.welt.sendParticles(art, this.koerper.getX(), this.koerper.getY() + 1.0, this.koerper.getZ(), anzahl, 0.3, 0.6, 0.3, 0.05);
      }
   }
}
