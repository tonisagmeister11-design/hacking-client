package net.glowcube.client.agent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.glowcube.client.GlowCubeClient;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class Agent implements AgentArbeiter {
   private static final int SCHRITT_TICKS = 4;
   private static final int SUCH_WEITE = 20;
   private static final int SUCH_HOEHE = 12;
   private static final int NAH_GENUG = 48;
   private static final int MAX_BAUSTEINE = 64;
   private final UUID besitzer;
   private final Auftrag auftrag;
   private final int nummer;
   private final String art;
   private AgentWerte werte = AgentWerte.STANDARD;
   private final SimpleContainer lager = new SimpleContainer(36);
   private ServerLevel welt;
   private Mannequin koerper;
   private Agent.Zustand zustand = Agent.Zustand.ARBEITEN;
   private BlockPos fuesse;
   private List<BlockPos> pfad;
   private int pfadIndex;
   private Vec3 bewegVon;
   private Vec3 bewegNach;
   private int bewegTick;
   private int bewegDauer;
   private BlockPos turmBlock;
   private BlockPos abbauPos;
   private int abbauFortschritt;
   private int abbauDauer;
   private BlockPos zielBlock;
   private int planPause;
   private int richtung;
   private final Set<Long> gesperrt = new HashSet<>();
   private int gesperrtAlter;
   private int zurueckTicks;
   private int wurfPause;
   private BlockPos heimat;
   private BlockPos arbeitsPlatz;
   private ServerLevel arbeitsWelt;
   private int kisteTicks;
   private int tunnelDx;
   private int tunnelDz;
   private int tunnelBreite = 3;
   private int tunnelHoehe = 3;
   private int tunnelSchritt;
   private int tunnelVersuche;
   private final Set<Long> erzwungen = new HashSet<>();
   private int ticks;
   private int abgebaut;
   private int geliefert;
   private boolean voll;

   private Agent(UUID besitzer, Auftrag auftrag, int nummer, String art) {
      this.besitzer = besitzer;
      this.auftrag = auftrag;
      this.nummer = nummer;
      this.art = art;
   }

   static Agent erschaffen(ServerPlayer spieler, Auftrag auftrag, int nummer, String art, AgentWerte werte) {
      Agent agent = new Agent(spieler.getUUID(), auftrag, nummer, art);
      agent.werte = werte;
      int blick = Math.floorMod(Math.round(spieler.getYRot() / 90.0F), 4);
      agent.richtung = auftrag == Auftrag.TUNNEL ? blick : (blick + nummer - 1) % 4;
      ServerLevel welt = spieler.level();
      BlockPos start = spieler.blockPosition();
      AgentWelt.WeltOrt ort = AgentWelt.ort(spieler.getUUID());
      if (ort != null) {
         welt = ort.welt();
         start = ort.pos();
      }

      agent.heimat = start;
      if (auftrag == Auftrag.TUNNEL) {
         int[][] r = new int[][]{{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
         agent.tunnelDx = r[blick][0];
         agent.tunnelDz = r[blick][1];
         switch (art) {
            case "1x2":
               agent.tunnelBreite = 1;
               agent.tunnelHoehe = 2;
               break;
            case "2x2":
               agent.tunnelBreite = 2;
               agent.tunnelHoehe = 2;
               break;
            default:
               agent.tunnelBreite = 3;
               agent.tunnelHoehe = 3;
         }

         agent.lager.addItem(new ItemStack(Items.COBBLESTONE, 64));
      }

      BlockPos platz = sichererPlatzBei(welt, start, nummer);
      if (!agent.koerperBauen(welt, platz)) {
         return null;
      } else {
         agent.effekt(ParticleTypes.PORTAL, 40);
         return agent;
      }
   }

   private boolean koerperBauen(ServerLevel neueWelt, BlockPos platz) {
      Mannequin neu = AgentFassung.mannequin(neueWelt);
      if (neu == null) {
         return false;
      } else {
         neu.snapTo(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5, this.richtung * 90.0F, 0.0F);
         neu.setNoGravity(true);
         AgentFassung.unverwundbar(neu);
         neu.setCustomNameVisible(true);
         neu.setItemSlot(
            EquipmentSlot.MAINHAND,
            (this.auftrag == Auftrag.HOLZ ? AgentBloecke.AXT : (this.auftrag == Auftrag.BAUER ? AgentBloecke.HACKE : AgentBloecke.SPITZHACKE)).copy()
         );
         neu.setGlowingTag(this.werte.leuchten());
         if (!neueWelt.addFreshEntity(neu)) {
            return false;
         } else {
            if (this.koerper != null && !this.koerper.isRemoved()) {
               this.koerper.discard();
            }

            this.chunksFreigeben();
            this.welt = neueWelt;
            this.koerper = neu;
            this.fuesse = platz;
            this.namenAktualisieren();
            return true;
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
   public Entity koerper() {
      return this.koerper;
   }

   @Override
   public String zustandText() {
      return switch (this.zustand) {
         case KISTE -> "zur Kiste";
         case ZURUECK, ABLIEFERN -> "kommt zurueck";
         case FERTIG -> "fertig";
         default -> this.auftrag == Auftrag.TUNNEL
            ? "graebt " + this.tunnelSchritt + "/" + this.werte.zahl()
            : (this.abbauPos != null ? "baut ab" : (this.pfad != null ? "unterwegs" : "sucht"));
      };
   }

   @Override
   public int beute() {
      return AgentKiste.anzahl(this.lager);
   }

   @Override
   public long reservierung() {
      return this.zielBlock != null ? this.zielBlock.asLong() : (this.abbauPos != null ? this.abbauPos.asLong() : Long.MIN_VALUE);
   }

   @Override
   public boolean beimZurueckkehren() {
      return this.zustand == Agent.Zustand.ZURUECK || this.zustand == Agent.Zustand.ABLIEFERN;
   }

   @Override
   public boolean fertig() {
      return this.zustand == Agent.Zustand.FERTIG;
   }

   @Override
   public String titel() {
      String name = this.auftrag.anzeigename() + " #" + this.nummer;
      if (this.auftrag == Auftrag.ERZ && !this.art.isEmpty() && !this.art.equals("Alle") || this.auftrag == Auftrag.TUNNEL) {
         name = name + " (" + this.art + ")";
      }

      return name;
   }

   @Override
   public void einstellen(AgentWerte neu) {
      this.werte = neu;
      if (this.koerper != null) {
         this.koerper.setGlowingTag(neu.leuchten());
      }

      if (this.abbauPos != null) {
         this.abbauDauer = this.abbauZeit(this.welt.getBlockState(this.abbauPos), this.abbauPos);
      }
   }

   private int schrittTicks(boolean stufe) {
      int basis = (int)Math.max(1L, Math.round(4.0 / Math.max(1.0, this.werte.tempo())));
      return stufe ? basis + 1 : basis;
   }

   private int abbauZeit(BlockState s, BlockPos pos) {
      int normal = AgentBloecke.abbauTicks(this.welt, pos, s);
      return Math.max(1, (int)Math.round(normal / Math.max(1.0, this.werte.abbauTempo())));
   }

   @Override
   public void zurueckrufen() {
      if (this.zustand == Agent.Zustand.ARBEITEN || this.zustand == Agent.Zustand.KISTE) {
         this.abbauAbbrechen();
         this.pfad = null;
         this.zurueckTicks = 0;
         this.zustand = Agent.Zustand.ZURUECK;
      }
   }

   @Override
   public void tick(MinecraftServer server) {
      if (this.zustand != Agent.Zustand.FERTIG) {
         this.ticks++;
         if (this.koerper != null && !this.koerper.isRemoved()) {
            if (this.ticks % 40 == 1) {
               this.chunksHalten();
            }

            if (this.ticks % 20 == 0) {
               this.namenAktualisieren();
            }

            if (++this.gesperrtAlter > 600) {
               this.gesperrt.clear();
               this.gesperrtAlter = 0;
            }

            ServerPlayer spieler = server.getPlayerList().getPlayer(this.besitzer);
            if (this.bewegNach != null) {
               this.bewegen();
            } else if (this.abbauPos != null) {
               this.abbauen();
            } else if (!this.fallen()) {
               Vec3 mitte = Vec3.atBottomCenterOf(this.fuesse);
               if (this.koerper.position().distanceToSqr(mitte) > 0.01) {
                  this.koerper.snapTo(mitte.x, mitte.y, mitte.z, this.koerper.getYRot(), this.koerper.getXRot());
               }

               switch (this.zustand) {
                  case ARBEITEN:
                     if (this.auftrag == Auftrag.TUNNEL) {
                        this.tunnelArbeiten();
                     } else {
                        this.arbeiten();
                     }
                     break;
                  case KISTE:
                     this.zurKiste();
                     break;
                  case ZURUECK:
                     this.zurueckkehren(spieler);
                     break;
                  case ABLIEFERN:
                     this.abliefern(spieler);
               }
            }
         } else {
            this.notfallUebergabe(server);
            this.zustand = Agent.Zustand.FERTIG;
         }
      }
   }

   private void arbeiten() {
      if (this.voll) {
         this.vollGeworden();
      } else if (this.pfad != null && this.pfadIndex < this.pfad.size()) {
         this.schritt();
      } else {
         this.pfad = null;
         if (this.zielBlock != null) {
            BlockState s = this.welt.getBlockState(this.zielBlock);
            if (AgentBloecke.istZiel(s, this.auftrag, this.art) && erreichbar(this.fuesse, this.zielBlock)) {
               this.abbauStarten(this.zielBlock);
               this.zielBlock = null;
               return;
            }

            this.zielBlock = null;
         }

         if (this.planPause > 0) {
            this.planPause--;
         } else {
            if (!this.zielPlanen()) {
               this.erkunden();
            }
         }
      }
   }

   private List<BlockPos> eigenerSektor(List<BlockPos> kandidaten) {
      int[] rang = AgentWelt.rang(this);
      if (rang[1] <= 1) {
         return kandidaten;
      } else {
         double breite = (Math.PI * 2) / rang[1];
         double von = rang[0] * breite;
         List<BlockPos> meine = new ArrayList<>();

         for (BlockPos p : kandidaten) {
            double winkel = Math.atan2(p.getZ() + 0.5 - (this.heimat.getZ() + 0.5), p.getX() + 0.5 - (this.heimat.getX() + 0.5));
            winkel = (winkel + (Math.PI * 2)) % (Math.PI * 2);
            if (winkel >= von && winkel < von + breite) {
               meine.add(p);
            }
         }

         return meine.isEmpty() ? kandidaten : meine;
      }
   }

   private boolean zielPlanen() {
      if (this.werte.xray()) {
         return this.xrayPlanen();
      } else {
         List<BlockPos> kandidaten = new ArrayList<>();
         Set<Long> belegt = AgentWelt.reserviertVonAnderen(this);
         MutableBlockPos p = new MutableBlockPos();
         boolean feld = this.auftrag == Auftrag.BAUER;
         BlockPos mitte = feld ? this.heimat : this.fuesse;
         int weite = feld ? Math.max(4, this.werte.zahl()) : 20;
         int hoehe = feld ? 6 : 12;

         for (int dy = -hoehe; dy <= hoehe; dy++) {
            for (int dx = -weite; dx <= weite; dx++) {
               for (int dz = -weite; dz <= weite; dz++) {
                  p.set(mitte.getX() + dx, mitte.getY() + dy, mitte.getZ() + dz);
                  if (!this.welt.isOutsideBuildHeight(p)
                     && this.welt.isLoaded(p)
                     && !this.gesperrt.contains(p.asLong())
                     && !belegt.contains(p.asLong())
                     && (!feld || dx * dx + dz * dz <= weite * weite)
                     && AgentBloecke.istZiel(this.welt.getBlockState(p), this.auftrag, this.art)) {
                     kandidaten.add(p.immutable());
                  }
               }
            }
         }

         if (kandidaten.isEmpty()) {
            return false;
         } else {
            kandidaten = this.eigenerSektor(kandidaten);
            kandidaten.sort((a, b) -> Double.compare(a.distSqr(this.fuesse), b.distSqr(this.fuesse)));
            AgentPfad suche = feld ? new AgentPfad(this.welt, false, false) : new AgentPfad(this.welt, this.bausteine() > 0);

            for (int i = 0; i < Math.min(4, kandidaten.size()); i++) {
               BlockPos ziel = kandidaten.get(i);
               if (erreichbar(this.fuesse, ziel)) {
                  this.zielBlock = ziel;
                  return true;
               }

               List<BlockPos> weg = suche.suchen(this.fuesse, n -> erreichbar(n, ziel), ziel, 6000, 48);
               if (weg != null) {
                  this.pfadSetzen(weg);
                  this.zielBlock = ziel;
                  return true;
               }

               this.gesperrt.add(ziel.asLong());
            }

            return false;
         }
      }
   }

   private boolean xrayPlanen() {
      Set<Long> meiden = new HashSet<>(this.gesperrt);
      meiden.addAll(AgentWelt.reserviertVonAnderen(this));
      List<BlockPos> kandidaten = AgentXray.suchen(this.welt, this.fuesse, this.werte.xrayChunks(), this.auftrag, this.art, meiden);
      if (kandidaten.isEmpty()) {
         return false;
      } else {
         kandidaten = this.eigenerSektor(kandidaten);
         AgentPfad suche = new AgentPfad(this.welt, this.bausteine() > 0);

         for (int i = 0; i < Math.min(3, kandidaten.size()); i++) {
            BlockPos ziel = kandidaten.get(i);
            if (erreichbar(this.fuesse, ziel)) {
               this.zielBlock = ziel;
               return true;
            }

            if (ziel.distManhattan(this.fuesse) > 40) {
               break;
            }

            List<BlockPos> weg = suche.suchen(this.fuesse, n -> erreichbar(n, ziel), ziel, 10000, 64);
            if (weg != null) {
               this.pfadSetzen(weg);
               this.zielBlock = ziel;
               return true;
            }

            this.gesperrt.add(ziel.asLong());
         }

         BlockPos zielx = kandidaten.get(0);
         double abstand = Math.sqrt(zielx.distSqr(this.fuesse));
         if (abstand <= 12.0) {
            this.gesperrt.add(zielx.asLong());
            return false;
         } else {
            double f = 12.0 / abstand;
            BlockPos etappe = new BlockPos(
               this.fuesse.getX() + (int)Math.round((zielx.getX() - this.fuesse.getX()) * f),
               this.fuesse.getY() + (int)Math.round((zielx.getY() - this.fuesse.getY()) * f),
               this.fuesse.getZ() + (int)Math.round((zielx.getZ() - this.fuesse.getZ()) * f)
            );
            List<BlockPos> weg = suche.suchen(this.fuesse, n -> n.distManhattan(etappe) <= 2, etappe, 8000, 40);
            if (weg != null && !weg.isEmpty()) {
               this.pfadSetzen(weg);
               return true;
            } else {
               this.gesperrt.add(zielx.asLong());
               return false;
            }
         }
      }
   }

   private void erkunden() {
      if (this.auftrag == Auftrag.BAUER) {
         if (this.fuesse.distManhattan(this.heimat) > 3) {
            BlockPos h = this.heimat;
            List<BlockPos> weg = new AgentPfad(this.welt, false, false).suchen(this.fuesse, n -> n.distManhattan(h) <= 2, h, 6000, 48);
            if (weg != null && !weg.isEmpty()) {
               this.pfadSetzen(weg);
               return;
            }
         }

         this.planPause = 40;
      } else {
         int[][] r = new int[][]{{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
         int dx = r[this.richtung][0];
         int dz = r[this.richtung][1];
         BlockPos wegpunkt;
         if (this.auftrag == Auftrag.HOLZ) {
            int x = this.fuesse.getX() + dx * 12;
            int z = this.fuesse.getZ() + dz * 12;
            wegpunkt = new BlockPos(x, this.welt.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
         } else {
            int zielY = this.auftrag == Auftrag.STEIN ? this.fuesse.getY() - 4 : AgentBloecke.besteHoehe(this.auftrag, this.art, this.welt);
            int y = this.fuesse.getY() + Math.clamp(zielY - this.fuesse.getY(), -6, 6);
            wegpunkt = new BlockPos(this.fuesse.getX() + dx * 8, y, this.fuesse.getZ() + dz * 8);
         }

         AgentPfad suche = new AgentPfad(this.welt, this.bausteine() > 0);
         BlockPos wp = wegpunkt;
         List<BlockPos> weg = suche.suchen(this.fuesse, n -> n.distManhattan(wp) <= 2, wp, 6000, 40);
         if (weg != null && !weg.isEmpty()) {
            this.pfadSetzen(weg);
         } else {
            this.richtung = (this.richtung + 1) % 4;
            this.planPause = 10;
         }
      }
   }

   private static boolean erreichbar(BlockPos f, BlockPos ziel) {
      int dx = Math.abs(ziel.getX() - f.getX());
      int dz = Math.abs(ziel.getZ() - f.getZ());
      int dy = ziel.getY() - f.getY();
      return dx <= 1 && dz <= 1 && dy >= -1 && dy <= 4 ? dx != 0 || dz != 0 || dy != 0 && dy != 1 : false;
   }

   private void pfadSetzen(List<BlockPos> weg) {
      this.pfad = weg;
      this.pfadIndex = 0;
   }

   private void schritt() {
      BlockPos nach = this.pfad.get(this.pfadIndex);
      int dy = nach.getY() - this.fuesse.getY();
      boolean seitlich = nach.getX() != this.fuesse.getX() || nach.getZ() != this.fuesse.getZ();
      List<BlockPos> frei = new ArrayList<>(3);
      if (seitlich && dy == 1) {
         frei.add(this.fuesse.above(2));
         frei.add(nach.above());
         frei.add(nach);
      } else if (seitlich && dy == -1) {
         frei.add(nach.above(2));
         frei.add(nach.above());
         frei.add(nach);
      } else if (seitlich) {
         frei.add(nach.above());
         frei.add(nach);
      } else if (dy == -1) {
         frei.add(nach);
      } else {
         frei.add(nach.above());
      }

      for (BlockPos zelle : frei) {
         BlockState s = this.welt.getBlockState(zelle);
         if (!AgentBloecke.frei(this.welt, zelle, s)) {
            if (AgentBloecke.abbaubar(this.welt, zelle, s)) {
               this.abbauStarten(zelle);
            } else {
               this.pfad = null;
            }

            return;
         }
      }

      this.turmBlock = null;
      if (!seitlich && dy == 1) {
         if (this.bausteine() == 0) {
            this.pfad = null;
            return;
         }

         this.turmBlock = this.fuesse;
      } else {
         BlockPos unten = nach.below();
         if (!AgentBloecke.traegt(this.welt, unten, this.welt.getBlockState(unten)) && !this.bausteinSetzen(unten)) {
            this.pfad = null;
            return;
         }
      }

      this.bewegungStarten(nach, this.schrittTicks(seitlich && dy != 0));
      this.pfadIndex++;
   }

   private void bewegungStarten(BlockPos nach, int dauer) {
      this.bewegVon = this.koerper.position();
      this.bewegNach = Vec3.atBottomCenterOf(nach);
      this.bewegTick = 0;
      this.bewegDauer = dauer;
      Vec3 d = this.bewegNach.subtract(this.bewegVon);
      if (d.horizontalDistanceSqr() > 0.01) {
         float gier = (float)(Mth.atan2(d.z, d.x) * 180.0F / (float)Math.PI) - 90.0F;
         this.ausrichten(gier, 0.0F);
      }

      this.fuesse = nach;
   }

   private void bewegen() {
      this.bewegTick++;
      double t = Math.min(1.0, (double)this.bewegTick / this.bewegDauer);
      Vec3 p = this.bewegVon.lerp(this.bewegNach, t);
      this.koerper.snapTo(p.x, p.y, p.z, this.koerper.getYRot(), this.koerper.getXRot());
      if (t >= 1.0) {
         this.bewegNach = null;
         if (this.turmBlock != null) {
            this.bausteinSetzen(this.turmBlock);
            this.turmBlock = null;
         }
      }
   }

   private boolean fallen() {
      BlockPos unten = this.fuesse.below();
      BlockState s = this.welt.getBlockState(unten);
      if (AgentBloecke.traegt(this.welt, unten, s) || !this.welt.isLoaded(unten) || this.welt.isOutsideBuildHeight(unten)) {
         return false;
      } else if (!AgentBloecke.frei(this.welt, unten, s)) {
         this.bausteinSetzen(unten);
         return false;
      } else {
         this.pfad = null;
         this.bewegungStarten(unten, 2);
         return true;
      }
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

   private void abbauStarten(BlockPos pos) {
      BlockState s = this.welt.getBlockState(pos);
      this.abbauPos = pos;
      this.abbauFortschritt = 0;
      this.abbauDauer = this.abbauZeit(s, pos);
      this.koerper.setItemSlot(EquipmentSlot.MAINHAND, (this.auftrag == Auftrag.BAUER ? AgentBloecke.HACKE : AgentBloecke.werkzeug(s)).copy());
      this.anschauen(Vec3.atCenterOf(pos));
      AgentFassung.schwingen(this.koerper);
   }

   private void abbauen() {
      BlockState s = this.welt.getBlockState(this.abbauPos);
      if (AgentBloecke.frei(this.welt, this.abbauPos, s)) {
         this.abbauAbbrechen();
      } else {
         this.abbauFortschritt++;
         this.anschauen(Vec3.atCenterOf(this.abbauPos));
         if (this.abbauFortschritt % 4 == 0) {
            AgentFassung.schwingen(this.koerper);
         }

         int stufe = Math.min(9, this.abbauFortschritt * 10 / Math.max(1, this.abbauDauer));
         this.welt.destroyBlockProgress(this.koerper.getId(), this.abbauPos, stufe);
         if (this.abbauFortschritt >= this.abbauDauer) {
            boolean ziel = AgentBloecke.istZiel(s, this.auftrag, this.art);
            ItemStack werkzeug = AgentBloecke.werkzeug(s);
            List<ItemStack> beute = Block.getDrops(s, this.welt, this.abbauPos, this.welt.getBlockEntity(this.abbauPos), this.koerper, werkzeug);
            this.welt.destroyBlockProgress(this.koerper.getId(), this.abbauPos, -1);
            this.welt.destroyBlock(this.abbauPos, false, this.koerper, 512);
            AgentFassung.schwingen(this.koerper);
            if (ziel) {
               this.abgebaut++;
            }

            for (ItemStack stapel : beute) {
               this.einlagern(stapel, ziel);
            }

            if (ziel && this.auftrag == Auftrag.BAUER) {
               this.neuPflanzen(this.abbauPos, s);
            }

            this.abbauPos = null;
         }
      }
   }

   private void abbauAbbrechen() {
      if (this.abbauPos != null && this.koerper != null) {
         this.welt.destroyBlockProgress(this.koerper.getId(), this.abbauPos, -1);
      }

      this.abbauPos = null;
   }

   private void einlagern(ItemStack stapel, boolean vomZiel) {
      if (!stapel.isEmpty()) {
         boolean behalten = vomZiel
            || this.auftrag == Auftrag.STEIN
            || this.auftrag == Auftrag.BAUER
            || AgentBloecke.istBaustein(stapel) && this.bausteine() < 64;
         if (behalten) {
            ItemStack rest = this.lager.addItem(stapel);
            if (!rest.isEmpty() && !this.voll) {
               this.voll = true;
               ServerPlayer spieler = this.welt.getServer().getPlayerList().getPlayer(this.besitzer);
               if (spieler != null) {
                  AgentWelt.melden(
                     spieler,
                     ChatFormatting.YELLOW,
                     this.titel()
                        + (
                           AgentWelt.kiste(this.besitzer) != null
                              ? ": Inventar voll - ich bringe alles in die Sammelkiste."
                              : ": Inventar voll - ich komme zurueck."
                        )
                  );
               }
            }
         }
      }
   }

   private int bausteine() {
      int n = 0;

      for (int i = 0; i < this.lager.getContainerSize(); i++) {
         ItemStack s = this.lager.getItem(i);
         if (AgentBloecke.istBaustein(s)) {
            n += s.getCount();
         }
      }

      return n;
   }

   private boolean bausteinSetzen(BlockPos pos) {
      BlockState dort = this.welt.getBlockState(pos);
      if (!dort.canBeReplaced()) {
         return false;
      } else {
         for (int i = 0; i < this.lager.getContainerSize(); i++) {
            ItemStack s = this.lager.getItem(i);
            if (AgentBloecke.istBaustein(s) && s.getItem() instanceof BlockItem block) {
               BlockState gesetzt = block.getBlock().defaultBlockState();
               this.welt.setBlockAndUpdate(pos, gesetzt);
               s.shrink(1);
               this.lager.setChanged();
               this.anschauen(Vec3.atCenterOf(pos));
               AgentFassung.schwingen(this.koerper);
               gesetzt.getSounds(this.welt).placeSound().ifPresent(ton -> this.welt.playSound(null, pos, ton.value(), SoundSource.BLOCKS, 1.0F, 1.0F));
               return true;
            }
         }

         return false;
      }
   }

   private void vollGeworden() {
      AgentWelt.WeltOrt kiste = AgentWelt.kiste(this.besitzer);
      if (kiste != null && AgentKiste.istKiste(kiste.welt(), kiste.pos())) {
         this.abbauAbbrechen();
         this.pfad = null;
         this.zielBlock = null;
         this.arbeitsPlatz = this.fuesse;
         this.arbeitsWelt = this.welt;
         this.kisteTicks = 0;
         this.zustand = Agent.Zustand.KISTE;
      } else {
         this.zurueckrufen();
      }
   }

   private boolean behaeltBeimAbladen(ItemStack stapel) {
      return this.auftrag != Auftrag.STEIN && AgentBloecke.istBaustein(stapel);
   }

   private void zurKiste() {
      AgentWelt.WeltOrt kiste = AgentWelt.kiste(this.besitzer);
      if (kiste == null) {
         this.zustand = Agent.Zustand.ZURUECK;
         this.zurueckTicks = 0;
      } else {
         this.kisteTicks++;
         BlockPos ziel = kiste.pos();
         boolean andereWelt = kiste.welt() != this.welt;
         double abstand = andereWelt ? Double.MAX_VALUE : Math.sqrt(this.fuesse.distSqr(ziel));
         if (!andereWelt && abstand <= 2.5) {
            this.anschauen(Vec3.atCenterOf(ziel));
            AgentFassung.schwingen(this.koerper);
            ServerPlayer spieler = this.welt.getServer().getPlayerList().getPlayer(this.besitzer);
            int bewegt = AgentKiste.einlagern(this.welt, ziel, this.lager, this::behaeltBeimAbladen);
            if (bewegt < 0) {
               if (spieler != null) {
                  AgentWelt.melden(spieler, ChatFormatting.YELLOW, this.titel() + ": Die Sammelkiste ist weg - ich komme zu dir.");
               }

               this.zustand = Agent.Zustand.ZURUECK;
               this.zurueckTicks = 0;
            } else {
               this.geliefert += bewegt;
               this.welt.playSound(null, ziel, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.6F, 1.0F);

               for (int i = 0; i < this.lager.getContainerSize(); i++) {
                  ItemStack rest = this.lager.getItem(i);
                  if (!rest.isEmpty() && !this.behaeltBeimAbladen(rest)) {
                     if (spieler != null) {
                        AgentWelt.melden(spieler, ChatFormatting.YELLOW, this.titel() + ": Die Sammelkiste ist voll - ich komme zu dir.");
                     }

                     this.zustand = Agent.Zustand.ZURUECK;
                     this.zurueckTicks = 0;
                     return;
                  }
               }

               this.voll = false;
               this.zustand = Agent.Zustand.ARBEITEN;
               this.pfad = null;
               this.planPause = 0;
               if (this.arbeitsPlatz != null && this.arbeitsWelt != null) {
                  this.teleportierenNach(this.arbeitsWelt, this.arbeitsPlatz);
               }
            }
         } else if (!andereWelt && !(abstand > 48.0) && this.kisteTicks <= 600) {
            if (this.pfad == null || this.pfadIndex >= this.pfad.size() || this.kisteTicks % 40 == 0) {
               List<BlockPos> weg = new AgentPfad(this.welt, this.bausteine() > 0).suchen(this.fuesse, n -> n.distManhattan(ziel) <= 2, ziel, 8000, 64);
               if (weg == null) {
                  this.teleportierenNach(kiste.welt(), ziel);
                  return;
               }

               this.pfadSetzen(weg);
               if (weg.isEmpty()) {
                  return;
               }
            }

            this.schritt();
         } else {
            this.teleportierenNach(kiste.welt(), ziel);
         }
      }
   }

   private void neuPflanzen(BlockPos pos, BlockState alt) {
      BlockState neu = alt.getBlock().defaultBlockState();
      if (this.welt.getBlockState(pos).isAir() && neu.canSurvive(this.welt, pos)) {
         Item saat = alt.getBlock().asItem();

         for (int i = 0; i < this.lager.getContainerSize(); i++) {
            ItemStack stapel = this.lager.getItem(i);
            if (stapel.is(saat)) {
               stapel.shrink(1);
               this.lager.setChanged();
               this.welt.setBlockAndUpdate(pos, neu);
               this.welt.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.8F, 1.0F);
               return;
            }
         }
      }
   }

   private BlockPos tunnelZelle(int schritt, int seite, int hoch) {
      return this.heimat.offset(this.tunnelDx * schritt - this.tunnelDz * seite, hoch, this.tunnelDz * schritt + this.tunnelDx * seite);
   }

   private int[] seiten() {
      return this.tunnelBreite == 1 ? new int[]{0} : (this.tunnelBreite == 2 ? new int[]{0, 1} : new int[]{-1, 0, 1});
   }

   private List<BlockPos> scheibe(int schritt) {
      List<BlockPos> zellen = new ArrayList<>();

      for (int hoch = 0; hoch < this.tunnelHoehe; hoch++) {
         for (int seite : this.seiten()) {
            zellen.add(this.tunnelZelle(schritt, seite, hoch));
         }
      }

      return zellen;
   }

   private void tunnelArbeiten() {
      if (this.voll) {
         this.vollGeworden();
      } else if (this.pfad != null && this.pfadIndex < this.pfad.size()) {
         this.schritt();
      } else {
         this.pfad = null;
         BlockPos stand = this.tunnelZelle(this.tunnelSchritt, 0, 0);
         if (!this.fuesse.equals(stand)) {
            List<BlockPos> weg = new AgentPfad(this.welt, this.bausteine() > 0).suchen(this.fuesse, nx -> nx.equals(stand), stand, 6000, 64);
            if (weg != null && !weg.isEmpty()) {
               this.pfadSetzen(weg);
            } else {
               for (BlockPos zelle : new BlockPos[]{stand, stand.above()}) {
                  BlockState zs = this.welt.getBlockState(zelle);
                  if (!AgentBloecke.frei(this.welt, zelle, zs) && AgentBloecke.abbaubar(this.welt, zelle, zs) && this.fuesse.distManhattan(zelle) <= 4) {
                     this.abbauStarten(zelle);
                     return;
                  }
               }

               this.koerper.snapTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, this.koerper.getYRot(), 0.0F);
               this.fuesse = stand;
            }
         } else if (this.tunnelSchritt >= Math.max(1, this.werte.zahl())) {
            this.tunnelFertig(null);
         } else {
            int naechste = this.tunnelSchritt + 1;
            List<BlockPos> vorn = this.scheibe(naechste);
            Set<BlockPos> offen = new HashSet<>(vorn);
            offen.addAll(this.scheibe(this.tunnelSchritt));

            for (BlockPos zellex : vorn) {
               for (Direction d : Direction.values()) {
                  BlockPos n = zellex.relative(d);
                  if (!offen.contains(n)) {
                     BlockState ns = this.welt.getBlockState(n);
                     if (!ns.getFluidState().isEmpty() && ns.canBeReplaced()) {
                        if (!this.bausteinSetzen(n)) {
                           this.tunnelFertig("Mir sind die Bausteine zum Abdichten ausgegangen");
                        }

                        return;
                     }
                  }
               }

               BlockState zs = this.welt.getBlockState(zellex);
               if (!zs.getFluidState().isEmpty() && zs.canBeReplaced()) {
                  if (!this.bausteinSetzen(zellex)) {
                     this.tunnelFertig("Mir sind die Bausteine zum Abdichten ausgegangen");
                  }

                  return;
               }
            }

            for (BlockPos zellex : vorn) {
               BlockState zs = this.welt.getBlockState(zellex);
               if (!AgentBloecke.frei(this.welt, zellex, zs)) {
                  if (++this.tunnelVersuche > 400) {
                     this.tunnelFertig("Hier komme ich nicht weiter");
                     return;
                  }

                  if (AgentBloecke.abbaubar(this.welt, zellex, zs)) {
                     this.abbauStarten(zellex);
                     return;
                  }

                  this.tunnelFertig("Ein Block, den ich nicht abbauen kann (z. B. Grundgestein)");
                  return;
               }
            }

            Set<BlockPos> hier = new HashSet<>(this.scheibe(this.tunnelSchritt));

            for (BlockPos zellexx : hier) {
               for (Direction dx : Direction.values()) {
                  BlockPos n = zellexx.relative(dx);
                  if (!hier.contains(n) && !offen.contains(n)) {
                     BlockState ns = this.welt.getBlockState(n);
                     if (AgentBloecke.istZiel(ns, this.auftrag, this.art) && AgentBloecke.abbaubar(this.welt, n, ns)) {
                        this.abbauStarten(n);
                        return;
                     }
                  }
               }
            }

            BlockPos ziel = this.tunnelZelle(naechste, 0, 0);
            BlockPos unten = ziel.below();
            if (!AgentBloecke.traegt(this.welt, unten, this.welt.getBlockState(unten)) && !this.bausteinSetzen(unten)) {
               this.tunnelFertig("Mir sind die Bausteine fuer den Boden ausgegangen");
            } else {
               this.tunnelVersuche = 0;
               this.bewegungStarten(ziel, this.schrittTicks(false));
               this.tunnelSchritt = naechste;
               if (this.tunnelSchritt % 8 == 0) {
                  this.fackelSetzen(this.tunnelSchritt);
               }
            }
         }
      }
   }

   private void fackelSetzen(int schritt) {
      int[] seiten = this.seiten();
      BlockPos p = this.tunnelBreite >= 2 ? this.tunnelZelle(schritt, seiten[seiten.length - 1], 0) : this.tunnelZelle(schritt - 1, 0, 0);
      if (this.welt.getBlockState(p).isAir() && AgentBloecke.traegt(this.welt, p.below(), this.welt.getBlockState(p.below()))) {
         this.welt.setBlockAndUpdate(p, Blocks.TORCH.defaultBlockState());
         Blocks.TORCH.defaultBlockState().getSounds(this.welt).placeSound().ifPresent(ton -> this.welt.playSound(null, p, ton.value(), SoundSource.BLOCKS, 0.8F, 1.2F));
      }
   }

   private void tunnelFertig(String grund) {
      ServerPlayer spieler = this.welt.getServer().getPlayerList().getPlayer(this.besitzer);
      if (spieler != null) {
         AgentWelt.melden(
            spieler,
            grund == null ? ChatFormatting.GREEN : ChatFormatting.YELLOW,
            this.titel()
               + (grund == null ? ": Tunnel fertig - " : ": " + grund + " - Tunnel endet nach ")
               + this.tunnelSchritt
               + " Bloecken, "
               + this.abgebaut
               + " Erze gefunden."
         );
      }

      this.zurueckrufen();
   }

   private void zurueckkehren(ServerPlayer spieler) {
      if (spieler != null) {
         this.zurueckTicks++;
         BlockPos ziel = spieler.blockPosition();
         boolean andereWelt = spieler.level() != this.welt;
         double abstand = andereWelt ? Double.MAX_VALUE : Math.sqrt(this.fuesse.distSqr(ziel));
         if (!andereWelt && abstand <= 2.5) {
            this.zustand = Agent.Zustand.ABLIEFERN;
            this.pfad = null;
         } else if (!andereWelt && !(abstand > 48.0) && this.zurueckTicks <= 600) {
            if (this.pfad == null || this.pfadIndex >= this.pfad.size() || this.zurueckTicks % 40 == 0) {
               AgentPfad suche = new AgentPfad(this.welt, this.bausteine() > 0);
               List<BlockPos> weg = suche.suchen(this.fuesse, n -> n.distManhattan(ziel) <= 2, ziel, 8000, 64);
               if (weg == null) {
                  this.teleportieren(spieler);
                  this.zustand = Agent.Zustand.ABLIEFERN;
                  return;
               }

               this.pfadSetzen(weg);
               if (weg.isEmpty()) {
                  this.zustand = Agent.Zustand.ABLIEFERN;
                  return;
               }
            }

            this.schritt();
         } else {
            this.teleportieren(spieler);
            this.zustand = Agent.Zustand.ABLIEFERN;
         }
      }
   }

   private void teleportieren(ServerPlayer spieler) {
      this.teleportierenNach(spieler.level(), spieler.blockPosition());
   }

   private void teleportierenNach(ServerLevel zielWelt, BlockPos um) {
      BlockPos platz = sichererPlatzBei(zielWelt, um, this.nummer);
      this.effekt(ParticleTypes.PORTAL, 40);
      this.welt.playSound(null, this.koerper.getX(), this.koerper.getY(), this.koerper.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.0F);
      this.pfad = null;
      this.abbauAbbrechen();
      if (zielWelt == this.welt) {
         this.koerper.snapTo(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5, this.koerper.getYRot(), 0.0F);
         this.fuesse = platz;
         this.chunksHalten();
      } else if (!this.koerperBauen(zielWelt, platz)) {
         return;
      }

      this.effekt(ParticleTypes.PORTAL, 40);
      this.welt.playSound(null, platz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.0F);
   }

   static BlockPos sichererPlatzBei(ServerLevel welt, BlockPos mitte) {
      return sichererPlatzBei(welt, mitte, 1);
   }

   static BlockPos sichererPlatzBei(ServerLevel welt, BlockPos mitte, int nummer) {
      int[][] ring = new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, -2}, {2, -2}, {-2, 2}, {1, 1}, {-1, -1}};
      int[][] versuche = new int[ring.length][];
      int start = Math.floorMod(nummer - 1, ring.length);

      for (int i = 0; i < ring.length; i++) {
         versuche[i] = ring[(start + i) % ring.length];
      }

      for (int[] v : versuche) {
         for (int dy = 0; dy >= -2; dy--) {
            BlockPos p = mitte.offset(v[0], dy, v[1]);

            for (int hoch = 0; hoch <= 2; hoch++) {
               BlockPos q = p.above(hoch);
               if (AgentBloecke.frei(welt, q, welt.getBlockState(q))
                  && AgentBloecke.frei(welt, q.above(), welt.getBlockState(q.above()))
                  && AgentBloecke.traegt(welt, q.below(), welt.getBlockState(q.below()))) {
                  return q;
               }
            }
         }
      }

      return mitte;
   }

   private void abliefern(ServerPlayer spieler) {
      if (spieler != null) {
         if (spieler.level() == this.welt && !(Math.sqrt(this.fuesse.distSqr(spieler.blockPosition())) > 5.0)) {
            this.anschauen(spieler.getEyePosition());
            if (this.wurfPause-- <= 0) {
               this.wurfPause = 3;

               for (int i = 0; i < this.lager.getContainerSize(); i++) {
                  ItemStack stapel = this.lager.getItem(i);
                  if (!stapel.isEmpty()) {
                     this.lager.setItem(i, ItemStack.EMPTY);
                     this.werfen(stapel, spieler);
                     this.geliefert = this.geliefert + stapel.getCount();
                     return;
                  }
               }

               AgentWelt.melden(
                  spieler, ChatFormatting.GREEN, this.titel() + " hat dir " + this.geliefert + " Items gebracht (" + this.abgebaut + " Bloecke abgebaut)."
               );
               this.effekt(ParticleTypes.POOF, 20);
               this.welt
                  .playSound(null, this.koerper.getX(), this.koerper.getY(), this.koerper.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.6F, 0.8F);
               this.koerper.discard();
               this.zustand = Agent.Zustand.FERTIG;
            }
         } else {
            this.zustand = Agent.Zustand.ZURUECK;
         }
      }
   }

   private void werfen(ItemStack stapel, ServerPlayer spieler) {
      Vec3 von = this.koerper.getEyePosition().subtract(0.0, 0.3, 0.0);
      Vec3 richtungZum = spieler.getEyePosition().subtract(von);
      Vec3 schwung = richtungZum.normalize().scale(Math.min(0.45, 0.12 * richtungZum.length())).add(0.0, 0.18, 0.0);
      ItemEntity wurf = new ItemEntity(this.welt, von.x, von.y, von.z, stapel, schwung.x, schwung.y, schwung.z);
      wurf.setPickUpDelay(8);
      this.welt.addFreshEntity(wurf);
      AgentFassung.schwingen(this.koerper);
   }

   @Override
   public void notfallUebergabe(MinecraftServer server) {
      ServerPlayer spieler = server.getPlayerList().getPlayer(this.besitzer);

      for (int i = 0; i < this.lager.getContainerSize(); i++) {
         ItemStack stapel = this.lager.getItem(i);
         if (!stapel.isEmpty()) {
            this.lager.setItem(i, ItemStack.EMPTY);
            if (spieler == null || !spieler.getInventory().add(stapel) || !stapel.isEmpty()) {
               ServerLevel wo = spieler != null ? spieler.level() : this.welt;
               Vec3 p = spieler != null ? spieler.position() : (this.koerper != null ? this.koerper.position() : Vec3.atCenterOf(this.fuesse));
               if (wo != null) {
                  wo.addFreshEntity(new ItemEntity(wo, p.x, p.y + 0.5, p.z, stapel));
               }
            }
         }
      }

      this.zustand = Agent.Zustand.FERTIG;
   }

   @Override
   public void aufraeumen() {
      this.abbauAbbrechen();
      this.chunksFreigeben();
      if (this.koerper != null && !this.koerper.isRemoved()) {
         this.koerper.discard();
      }
   }

   private void chunksHalten() {
      Set<Long> gewuenscht = new HashSet<>();

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            gewuenscht.add(AgentFassung.chunk(this.fuesse, dx, dz));
         }
      }

      for (long c : new ArrayList<>(this.erzwungen)) {
         if (!gewuenscht.contains(c)) {
            this.welt.setChunkForced(ChunkPos.getX(c), ChunkPos.getZ(c), false);
            this.erzwungen.remove(c);
         }
      }

      for (long cx : gewuenscht) {
         if (!this.erzwungen.contains(cx) && !this.welt.getForceLoadedChunks().contains(cx)) {
            this.welt.setChunkForced(ChunkPos.getX(cx), ChunkPos.getZ(cx), true);
            this.erzwungen.add(cx);
         }
      }
   }

   private void chunksFreigeben() {
      if (this.welt != null) {
         for (long c : this.erzwungen) {
            try {
               this.welt.setChunkForced(ChunkPos.getX(c), ChunkPos.getZ(c), false);
            } catch (RuntimeException var5) {
               GlowCubeClient.LOGGER.warn("GlowCube: Chunk nicht freigegeben", var5);
            }
         }

         this.erzwungen.clear();
      }
   }

   private void namenAktualisieren() {
      String text = this.titel() + (this.werte.xray() ? " [X-Ray]" : "") + (this.abgebaut > 0 ? " · " + this.abgebaut : "");
      if (this.zustand == Agent.Zustand.ZURUECK || this.zustand == Agent.Zustand.ABLIEFERN) {
         text = text + " → zurueck";
      } else if (this.zustand == Agent.Zustand.KISTE) {
         text = text + " → Kiste";
      } else if (this.auftrag == Auftrag.TUNNEL) {
         text = text + " · " + this.tunnelSchritt + "/" + this.werte.zahl();
      }

      this.koerper.setCustomName(Component.literal(text).withStyle(ChatFormatting.AQUA));
   }

   private void effekt(SimpleParticleType art, int anzahl) {
      if (this.koerper != null) {
         this.welt.sendParticles(art, this.koerper.getX(), this.koerper.getY() + 1.0, this.koerper.getZ(), anzahl, 0.3, 0.6, 0.3, 0.05);
      }
   }

   private static enum Zustand {
      ARBEITEN,
      KISTE,
      ZURUECK,
      ABLIEFERN,
      FERTIG;
   }
}
