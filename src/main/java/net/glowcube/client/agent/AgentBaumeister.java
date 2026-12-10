package net.glowcube.client.agent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.bauplan.Bauplaene;
import net.glowcube.client.bauplan.Bauplan;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class AgentBaumeister implements AgentArbeiter {
   private final UUID besitzer;
   private final int nummer;
   private final String planName;
   private int versatz;
   private int rechterRand;
   private AgentWerte werte;
   private MinecraftServer server;
   private int befuellt;
   private ServerLevel welt;
   private Mannequin koerper;
   private final ChunkHalter chunks = new ChunkHalter();
   private List<AgentBaumeister.Auftragsblock> liste;
   private int index;
   private double guthaben;
   private int gesetzt;
   private int abgeraeumt;
   private int unbekannt;
   private int ticks;
   private int schwungPause;
   private boolean fertig;
   private boolean abgebrochen;

   private AgentBaumeister(UUID besitzer, int nummer, String planName, AgentWerte werte) {
      this.besitzer = besitzer;
      this.nummer = nummer;
      this.planName = planName;
      this.werte = werte;
   }

   static AgentBaumeister erschaffen(ServerPlayer spieler, int nummer, String planName, AgentWerte werte, int linkerRand) {
      Bauplan plan = Bauplaene.laden(planName);
      if (plan == null) {
         AgentWelt.melden(
            spieler,
            ChatFormatting.RED,
            "Schematic \"" + planName + "\" gibt es nicht oder es ist kaputt. Eigene Schematics gehoeren nach " + Bauplaene.ordner()
         );
         return null;
      } else {
         AgentBaumeister b = new AgentBaumeister(spieler.getUUID(), nummer, planName, werte);
         ServerLevel welt = spieler.level();
         BlockPos ursprung = spieler.blockPosition();
         AgentWelt.WeltOrt ort = AgentWelt.ort(spieler.getUUID());
         if (ort != null) {
            welt = ort.welt();
            ursprung = ort.pos();
         }

         b.welt = welt;
         b.versatz = linkerRand > 0 ? linkerRand + plan.breite / 2 : 0;
         b.rechterRand = b.versatz + plan.breite - 1 - plan.breite / 2;
         b.liste = b.planen(plan, spieler, ursprung);
         if (!b.koerperBauen(Agent.sichererPlatzBei(welt, ursprung))) {
            return null;
         } else {
            b.effekt(ParticleTypes.PORTAL, 40);
            AgentWelt.melden(
               spieler,
               ChatFormatting.AQUA,
               "Builder: baue \"" + planName + "\" (" + plan.breite + "x" + plan.hoehe + "x" + plan.laenge + ", " + plan.festeBloecke() + " Bloecke)."
            );
            return b;
         }
      }
   }

   private List<AgentBaumeister.Auftragsblock> planen(Bauplan plan, ServerPlayer spieler, BlockPos ursprung) {
      Direction blick = spieler.getDirection();

      Rotation drehung = switch (blick) {
         case WEST -> Rotation.CLOCKWISE_90;
         case NORTH -> Rotation.CLOCKWISE_180;
         case EAST -> Rotation.COUNTERCLOCKWISE_90;
         default -> Rotation.NONE;
      };
      RegistryLookup<Block> bloecke = this.welt.registryAccess().lookupOrThrow(Registries.BLOCK);
      Map<String, BlockState> zwischenspeicher = new HashMap<>();
      List<AgentBaumeister.Auftragsblock> ergebnis = new ArrayList<>(plan.bloecke.size());
      int halbeBreite = plan.breite / 2;
      Map<Long, String> inhalte = new HashMap<>();

      for (Bauplan.Daten d : plan.daten) {
         inhalte.put(BlockPos.asLong(d.x(), d.y(), d.z()), d.snbt());
      }

      for (Bauplan.Block b : plan.bloecke) {
         BlockState zustand = zwischenspeicher.computeIfAbsent(b.zustand(), text -> lesen(bloecke, text));
         if (zustand == null) {
            this.unbekannt++;
         } else {
            int lx = b.x() - halbeBreite + this.versatz;
            int lz = b.z() + 2;
            int wx;
            int wz;
            switch (drehung) {
               case CLOCKWISE_90:
                  wx = -lz;
                  wz = lx;
                  break;
               case CLOCKWISE_180:
                  wx = -lx;
                  wz = -lz;
                  break;
               case COUNTERCLOCKWISE_90:
                  wx = lz;
                  wz = -lx;
                  break;
               default:
                  wx = lx;
                  wz = lz;
            }

            BlockPos pos = ursprung.offset(wx, b.y(), wz);
            ergebnis.add(new AgentBaumeister.Auftragsblock(pos, zustand.rotate(drehung), inhalte.get(BlockPos.asLong(b.x(), b.y(), b.z()))));
         }
      }

      ergebnis.sort((a, c) -> {
         if (a.pos.getY() != c.pos.getY()) {
            return Integer.compare(a.pos.getY(), c.pos.getY());
         } else if (a.pos.getX() != c.pos.getX()) {
            return Integer.compare(a.pos.getX(), c.pos.getX());
         } else {
            return (a.pos.getX() & 1) == 0 ? Integer.compare(a.pos.getZ(), c.pos.getZ()) : Integer.compare(c.pos.getZ(), a.pos.getZ());
         }
      });
      return ergebnis;
   }

   private static BlockState lesen(RegistryLookup<Block> bloecke, String text) {
      try {
         return BlockStateParser.parseForBlock(bloecke, text, false).blockState();
      } catch (Exception var3) {
         GlowCubeClient.LOGGER.warn("GlowCube: Blockzustand im Schematic unbekannt: {}", text);
         return null;
      }
   }

   private boolean koerperBauen(BlockPos platz) {
      Mannequin neu = AgentFassung.mannequin(this.welt);
      if (neu == null) {
         return false;
      } else {
         neu.snapTo(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5, 0.0F, 0.0F);
         neu.setNoGravity(true);
         AgentFassung.unverwundbar(neu);
         neu.setCustomNameVisible(true);
         neu.setGlowingTag(this.werte.leuchten());
         neu.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BRICKS));
         if (!this.welt.addFreshEntity(neu)) {
            return false;
         } else {
            this.koerper = neu;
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
      return Auftrag.BAUMEISTER;
   }

   @Override
   public int nummer() {
      return this.nummer;
   }

   int rechterRand() {
      return this.rechterRand;
   }

   @Override
   public String titel() {
      return "Builder-Agent #" + this.nummer + " (" + this.planName + ")";
   }

   @Override
   public Entity koerper() {
      return this.koerper;
   }

   @Override
   public String zustandText() {
      if (this.liste != null && !this.liste.isEmpty()) {
         return this.abgebrochen ? "hoert auf" : "baut " + Math.min(100, this.index * 100 / this.liste.size()) + "%";
      } else {
         return "baut";
      }
   }

   @Override
   public int beute() {
      return this.gesetzt;
   }

   @Override
   public boolean beimZurueckkehren() {
      return this.fertig;
   }

   @Override
   public boolean fertig() {
      return this.fertig;
   }

   @Override
   public void zurueckrufen() {
      if (!this.fertig) {
         this.abgebrochen = true;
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
         this.server = server;
         if (this.koerper != null && !this.koerper.isRemoved()) {
            ServerPlayer spieler = server.getPlayerList().getPlayer(this.besitzer);
            if (this.abgebrochen) {
               this.abschliessen(spieler, "abgebrochen");
            } else {
               if (this.ticks % 20 == 0) {
                  this.namenAktualisieren();
               }

               if (this.schwungPause > 0) {
                  this.schwungPause--;
               }

               this.guthaben = this.guthaben + Math.max(1.0, this.werte.abbauTempo()) / 20.0;
               int geprueft = 0;

               while (this.index < this.liste.size() && this.guthaben >= 1.0 && geprueft < 6000) {
                  AgentBaumeister.Auftragsblock a = this.liste.get(this.index);
                  if (++geprueft == 1 && this.ticks % 10 == 1) {
                     this.chunks.halten(this.welt, a.pos, 1);
                  }

                  BlockState jetzt = this.welt.getBlockState(a.pos);
                  if ((jetzt == a.zustand || jetzt.isAir() && a.zustand.isAir()) && a.snbt == null) {
                     this.index++;
                  } else {
                     this.setzen(a, jetzt);
                     this.index++;
                     this.guthaben--;
                  }
               }

               if (this.index >= this.liste.size()) {
                  this.abschliessen(spieler, "fertig");
               } else {
                  this.schweben(this.liste.get(this.index).pos);
               }
            }
         } else {
            this.fertig = true;
         }
      }
   }

   private void setzen(AgentBaumeister.Auftragsblock a, BlockState jetzt) {
      int still = 18;
      boolean abraeumen = !jetzt.isAir() && jetzt != a.zustand && !jetzt.canBeReplaced();
      if (abraeumen) {
         this.welt.levelEvent(2001, a.pos, Block.getId(jetzt));
         this.abgeraeumt++;
      }

      if (jetzt != a.zustand) {
         this.welt.setBlock(a.pos, a.zustand, still);
         if (!a.zustand.isAir()) {
            this.gesetzt++;
            if (this.gesetzt % 3 == 0) {
               a.zustand.getSounds(this.welt).placeSound().ifPresent(ton -> this.welt.playSound(null, a.pos, ton.value(), SoundSource.BLOCKS, 0.7F, 1.0F));
            }
         }
      }

      if (a.snbt != null) {
         this.inhaltSetzen(a);
      }

      if (this.schwungPause == 0) {
         ItemStack hand = !abraeumen && !a.zustand.isAir() ? new ItemStack(a.zustand.getBlock().asItem()) : AgentBloecke.werkzeug(jetzt).copy();
         this.koerper.setItemSlot(EquipmentSlot.MAINHAND, hand.isEmpty() ? AgentBloecke.SPITZHACKE.copy() : hand);
         this.anschauen(Vec3.atCenterOf(a.pos));
         AgentFassung.schwingen(this.koerper);
         this.schwungPause = 4;
      }
   }

   private void inhaltSetzen(AgentBaumeister.Auftragsblock a) {
      try {
         CommandSourceStack quelle = this.server.createCommandSourceStack().withLevel(this.welt).withSuppressedOutput();
         this.server.getCommands().performPrefixedCommand(quelle, "data merge block " + a.pos.getX() + " " + a.pos.getY() + " " + a.pos.getZ() + " " + a.snbt);
         this.befuellt++;
      } catch (RuntimeException var3) {
         GlowCubeClient.LOGGER.warn("GlowCube: Inhalt bei {} nicht gesetzt", a.pos, var3);
      }
   }

   private void schweben(BlockPos an) {
      Vec3 ziel = new Vec3(an.getX() + 0.5, an.getY() + 2.2, an.getZ() - 1.5);
      Vec3 jetzt = this.koerper.position();
      Vec3 d = ziel.subtract(jetzt);
      double schritt = 0.35 * Math.max(1.0, this.werte.tempo());
      Vec3 neu = d.length() <= schritt ? ziel : jetzt.add(d.normalize().scale(schritt));
      this.koerper.snapTo(neu.x, neu.y, neu.z, this.koerper.getYRot(), this.koerper.getXRot());
   }

   private void abschliessen(ServerPlayer spieler, String wie) {
      if (spieler != null) {
         String text = "Builder: \""
            + this.planName
            + "\" "
            + wie
            + " - "
            + this.gesetzt
            + " Bloecke gesetzt, "
            + this.abgeraeumt
            + " abgeraeumt"
            + (this.befuellt > 0 ? ", " + this.befuellt + " Truhen/Schilder befuellt" : "")
            + (this.unbekannt > 0 ? ", " + this.unbekannt + " unbekannte Bloecke ausgelassen" : "")
            + ".";
         AgentWelt.melden(spieler, wie.equals("fertig") ? ChatFormatting.GREEN : ChatFormatting.YELLOW, text);
      }

      this.effekt(ParticleTypes.POOF, 30);
      this.welt.playSound(null, this.koerper.getX(), this.koerper.getY(), this.koerper.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.6F, 1.2F);
      this.fertig = true;
   }

   private void anschauen(Vec3 punkt) {
      Vec3 auge = this.koerper.getEyePosition();
      Vec3 d = punkt.subtract(auge);
      float gier = (float)(Mth.atan2(d.z, d.x) * 180.0F / (float)Math.PI) - 90.0F;
      float neigung = (float)(-(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0F / (float)Math.PI));
      this.koerper.setYRot(gier);
      this.koerper.setXRot(neigung);
      this.koerper.setYHeadRot(gier);
      this.koerper.setYBodyRot(gier);
   }

   private void namenAktualisieren() {
      int prozent = this.liste.isEmpty() ? 100 : (int)(100L * this.index / this.liste.size());
      this.koerper.setCustomName(Component.literal(this.titel() + " · " + prozent + "%").withStyle(ChatFormatting.GREEN));
   }

   private void effekt(SimpleParticleType art, int anzahl) {
      if (this.koerper != null) {
         this.welt.sendParticles(art, this.koerper.getX(), this.koerper.getY() + 1.0, this.koerper.getZ(), anzahl, 0.3, 0.6, 0.3, 0.05);
      }
   }

   private record Auftragsblock(BlockPos pos, BlockState zustand, String snbt) {
   }
}
