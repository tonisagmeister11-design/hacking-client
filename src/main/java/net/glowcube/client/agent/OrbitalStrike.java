package net.glowcube.client.agent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.glowcube.client.bauplan.Bauplaene;
import net.glowcube.client.bauplan.Kanone;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;

final class OrbitalStrike {
   private static final Map<UUID, BlockPos> ZIELE = new HashMap<>();
   private static final List<OrbitalStrike.Einschlag> LAUFEND = new ArrayList<>();
   private static final ParticleOptions SIGNAL = new DustParticleOptions(16719904, 1.4F);
   private static final int SIGNAL_ENDE = 30;
   private static final int LADEN_ENDE = 65;
   private static final int ZUENDUNG = 80;
   private static final int SALVE_ENDE = 100;
   private static Kanone kanonePlan;

   private OrbitalStrike() {
   }

   static void registrieren() {
      UseBlockCallback.EVENT.register((UseBlockCallback)(spieler, welt, hand, treffer) -> {
         if (!welt.isClientSide() && spieler instanceof ServerPlayer sp) {
            BlockPos pos = treffer.getBlockPos();
            BlockState zustand = welt.getBlockState(pos);
            if (zustand.is(Blocks.LEVER) && welt.getBlockState(pos.below()).is(Blocks.LODESTONE) && !(Boolean)zustand.getValue(LeverBlock.POWERED)) {
               feuern(sp, pos);
            }

            return InteractionResult.PASS;
         } else {
            return InteractionResult.PASS;
         }
      });
      ServerTickEvents.END_SERVER_TICK.register(OrbitalStrike::tick);
   }

   static void zielSetzen(UUID spieler, BlockPos ziel) {
      ZIELE.put(spieler, ziel);
   }

   private static Kanone plan() {
      if (kanonePlan == null) {
         kanonePlan = Kanone.aus(Bauplaene.laden("Orbital-Strike-Cannon"));
      }

      return kanonePlan;
   }

   private static void feuern(ServerPlayer spieler, BlockPos hebel) {
      ServerLevel welt = spieler.level();
      Kanone kanone = plan();
      if (kanone == null) {
         AgentWelt.melden(spieler, ChatFormatting.RED, "Orbital Strike: der Bauplan der Kanone fehlt.");
      } else {
         int drehung = kanone.erkennen(
            hebel.getX(),
            hebel.getY(),
            hebel.getZ(),
            (x, y, z) -> BuiltInRegistries.BLOCK.getKey(welt.getBlockState(new BlockPos(x, y, z)).getBlock()).toString()
         );
         if (drehung < 0) {
            AgentWelt.melden(
               spieler,
               ChatFormatting.YELLOW,
               "Orbital Strike: hier steht keine Orbital Strike Cannon. Erst die Kanone bauen (Builder, Schematic Orbital-Strike-Cannon) - der Hebel sitzt ganz oben."
            );
         } else {
            BlockPos ziel = ZIELE.get(spieler.getUUID());
            if (ziel == null) {
               AgentWelt.melden(spieler, ChatFormatting.YELLOW, "Orbital Strike: erst ein Ziel setzen - /strike x y z (Koordinaten mit /coordinates).");
            } else {
               LAUFEND.add(new OrbitalStrike.Einschlag(welt, spieler, ziel, hebel, kanone, drehung));
               AgentWelt.melden(
                  spieler, ChatFormatting.RED, "Orbital Strike auf " + ziel.getX() + " " + ziel.getY() + " " + ziel.getZ() + " - die Kanone laeuft an!"
               );
               welt.playSound(null, hebel, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.6F);
            }
         }
      }
   }

   private static void anzeige(OrbitalStrike.Einschlag e, String text) {
      e.schuetze.connection.send(new ClientboundSetActionBarTextPacket(Component.literal(text).withStyle(ChatFormatting.GOLD)));
   }

   private static void tick(MinecraftServer server) {
      Iterator<OrbitalStrike.Einschlag> it = LAUFEND.iterator();

      while (it.hasNext()) {
         OrbitalStrike.Einschlag e = it.next();
         e.tick++;
         kanoneTick(e);
         if (e.tick >= e.ankunft) {
            einschlagTick(e, e.tick - e.ankunft + 1);
         }

         if (e.tick > e.ankunft + 200) {
            for (PrimedTnt tnt : e.salve) {
               tnt.discard();
            }

            e.chunks.freigeben();
            it.remove();
         }
      }
   }

   private static void kanoneTick(OrbitalStrike.Einschlag e) {
      ServerLevel w = e.welt;
      Kanone k = e.kanone;
      int t = e.tick;
      if (t <= 30) {
         if (t == 1) {
            anzeige(e, "1/4  Signal laeuft durch die Schaltung ...");
         }

         int von = k.leitung.size() * (t - 1) / 30;
         int bis = k.leitung.size() * t / 30;

         for (int i = von; i < bis; i++) {
            double[] o = e.ort(k.leitung.get(i));
            w.sendParticles(SIGNAL, o[0], o[1] - 0.3, o[2], 2, 0.15, 0.05, 0.15, 0.0);
         }

         if (t % 5 == 1 && !k.leitung.isEmpty()) {
            double[] o = e.ort(k.leitung.get(Math.min(bis, k.leitung.size() - 1)));
            w.playSound(null, o[0], o[1], o[2], SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 1.0F, 1.2F);
         }
      }

      if (t > 30 && t <= 65) {
         if (t == 31) {
            anzeige(e, "2/4  Ladearme: TNT wird gezuendet ...");
         }

         int dauer = 35;
         int von = k.ladung.size() * (t - 30 - 1) / dauer;
         int bis = k.ladung.size() * (t - 30) / dauer;

         for (int i = von; i < bis; i++) {
            double[] o = e.ort(k.ladung.get(i));
            w.sendParticles(ParticleTypes.FLAME, o[0], o[1] + 0.4, o[2], 12, 0.3, 0.3, 0.3, 0.02);
            w.sendParticles(ParticleTypes.LARGE_SMOKE, o[0], o[1] + 0.6, o[2], 4, 0.2, 0.2, 0.2, 0.01);
            w.playSound(null, o[0], o[1], o[2], SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 0.7F, 1.3F);
         }

         if (t % 4 == 0) {
            double[] o = e.ort(k.kern);
            w.playSound(null, o[0], o[1], o[2], SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.5F, 0.8F);
         }
      }

      if (t > 65 && t <= 80) {
         if (t == 66) {
            anzeige(e, "3/4  Zuendung!");
            double[] o = e.ort(k.kern);
            w.playSound(null, o[0], o[1], o[2], SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 1.5F, 1.6F);
         }

         for (int[] p : k.portale) {
            double[] o = e.ort(p);
            w.sendParticles(ParticleTypes.REVERSE_PORTAL, o[0], o[1], o[2], 6, 0.3, 0.4, 0.3, 0.05);
         }

         double[] o = e.ort(k.kern);
         w.sendParticles(ParticleTypes.PORTAL, o[0], o[1], o[2], 30, 1.5, 0.5, 1.5, 0.8);
         w.sendParticles(ParticleTypes.FLAME, o[0], o[1], o[2], 10, 1.0, 0.3, 1.0, 0.05);
      }

      if (t == 81) {
         anzeige(e, "4/4  Abschuss!");
         double[] kern = e.ort(k.kern);
         w.sendParticles(ParticleTypes.EXPLOSION_EMITTER, kern[0], kern[1], kern[2], 1, 0.0, 0.0, 0.0, 0.0);
         w.playSound(null, kern[0], kern[1], kern[2], (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4.0F, 0.7F);
         double[] mund = e.ort(k.muendung);

         for (double y = kern[1]; y <= mund[1]; y += 0.7) {
            w.sendParticles(ParticleTypes.FLAME, kern[0], y, kern[2], 3, 0.2, 0.2, 0.2, 0.02);
            w.sendParticles(ParticleTypes.CLOUD, kern[0], y, kern[2], 1, 0.3, 0.2, 0.3, 0.01);
         }
      }

      if (t > 80 && t <= 100 && (t - 80) % 4 == 1) {
         double[] mund = e.ort(k.muendung);
         PrimedTnt tnt = new PrimedTnt(w, mund[0], mund[1], mund[2], null);
         tnt.setFuse(60);
         tnt.setNoGravity(true);
         tnt.setDeltaMovement(0.0, 2.5, 0.0);
         w.addFreshEntity(tnt);
         e.salve.add(tnt);
         w.sendParticles(ParticleTypes.EXPLOSION, mund[0], mund[1], mund[2], 2, 0.3, 0.3, 0.3, 0.0);
         w.sendParticles(ParticleTypes.FLAME, mund[0], mund[1], mund[2], 20, 0.2, 0.5, 0.2, 0.08);
         w.playSound(null, mund[0], mund[1], mund[2], SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 4.0F, 0.5F);
         w.playSound(null, mund[0], mund[1], mund[2], (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.5F, 1.4F);
      }

      Iterator<PrimedTnt> s = e.salve.iterator();

      while (s.hasNext()) {
         PrimedTnt tnt = s.next();
         w.sendParticles(ParticleTypes.FIREWORK, tnt.getX(), tnt.getY() - 1.0, tnt.getZ(), 2, 0.1, 0.3, 0.1, 0.0);
         if (tnt.getFuse() <= 40 || tnt.isRemoved()) {
            tnt.discard();
            s.remove();
         }
      }
   }

   private static void einschlagTick(OrbitalStrike.Einschlag e, int t) {
      BlockPos z = e.ziel;
      if (t == 1) {
         for (int y = 0; y < 60; y += 2) {
            e.welt.sendParticles(ParticleTypes.END_ROD, z.getX() + 0.5, z.getY() + 1 + y, z.getZ() + 0.5, 3, 0.1, 0.5, 0.1, 0.01);
         }

         e.welt.playSound(null, z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.BLOCKS, 4.0F, 0.5F);
      }

      if (t % 8 == 0 && t <= 40) {
         int ring = t / 8 - 1;
         int radius = ring * 4;
         int anzahl = ring == 0 ? 3 : (int)Math.round((Math.PI * 2) * radius / 2.5);

         for (int i = 0; i < anzahl; i++) {
            double winkel = (Math.PI * 2) * i / anzahl + ring * 0.3;
            double x = z.getX() + 0.5 + Math.cos(winkel) * radius;
            double zz = z.getZ() + 0.5 + Math.sin(winkel) * radius;
            PrimedTnt tnt = new PrimedTnt(e.welt, x, z.getY() + 40, zz, null);
            tnt.setFuse(58 + e.welt.getRandom().nextInt(6));
            e.welt.addFreshEntity(tnt);
         }
      }
   }

   private static final class Einschlag {
      final ServerLevel welt;
      final ServerPlayer schuetze;
      final BlockPos ziel;
      final BlockPos hebel;
      final Kanone kanone;
      final int drehung;
      final int ankunft;
      final List<PrimedTnt> salve = new ArrayList<>();
      final ChunkHalter chunks = new ChunkHalter();
      int tick;

      Einschlag(ServerLevel welt, ServerPlayer schuetze, BlockPos ziel, BlockPos hebel, Kanone kanone, int drehung) {
         this.welt = welt;
         this.schuetze = schuetze;
         this.ziel = ziel;
         this.hebel = hebel;
         this.kanone = kanone;
         this.drehung = drehung;
         double weg = Math.sqrt(ziel.distSqr(hebel));
         this.ankunft = 120 + (int)Math.min(100.0, weg / 20.0);
         this.chunks.halten(welt, ziel, 1);
      }

      double[] ort(int[] rel) {
         int[] w = Kanone.drehen(rel, this.drehung);
         return new double[]{this.hebel.getX() + w[0] + 0.5, this.hebel.getY() + w[1] + 0.5, this.hebel.getZ() + w[2] + 0.5};
      }
   }
}
