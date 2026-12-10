package net.glowcube.client.matrix;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.mixin.DisplayAccessor;
import net.glowcube.client.mixin.ItemDisplayAccessor;
import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Server-Seite des Matrix-Hacks fuer die eigene Welt (integrierter Server).
 * Jede Nachricht wird neu auf Admin-Rechte geprueft: Spieler braucht Gamemaster-Rechte
 * (Einzelspieler mit Cheats oder OP). Laeuft immer im Server-Thread.
 */
public final class MatrixServer {
   private static final int BLOECKE_PRO_TICK = 40000;
   private static final int CHUNK_LADEN_PRO_ANFRAGE = 8;

   private record Sitzung(boolean warUnverwundbar) {
   }

   private record Auftrag(ServerLevel welt, Deque<long[]> spalten, int bisY, BlockState neu) {
   }

   private record Anzeige(Display.ItemDisplay schwert, int entfernenBei, int umschwingenBei) {
   }

   private static final Map<UUID, Sitzung> SITZUNGEN = new HashMap<>();
   private static final Deque<Auftrag> AUFTRAEGE = new ArrayDeque<>();
   private static final List<Anzeige> ANZEIGEN = new ArrayList<>();
   private static boolean vonUnsEingefroren;
   private static int tick;

   private MatrixServer() {
   }

   static void registrieren() {
      ServerTickEvents.END_SERVER_TICK.register(MatrixServer::tick);
      ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> beenden(handler.player, server));
      ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
         AUFTRAEGE.clear();
         ANZEIGEN.clear();
         SITZUNGEN.clear();
         vonUnsEingefroren = false;
      });
   }

   /** Admin = Gamemaster-Rechte (Einzelspieler mit Cheats bzw. OP auf dem LAN-Host). */
   private static boolean istAdmin(ServerPlayer spieler) {
      return spieler.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
   }

   private static void antworten(ServerPlayer an, byte[] daten) {
      ServerPlayNetworking.send(an, new MatrixPaket(daten));
   }

   private static void status(ServerPlayer an, boolean erlaubt, String text) {
      antworten(an, new MatrixProtokoll.Schreiber(MatrixProtokoll.S_STATUS).bool(erlaubt).t(text)
         .bool(an.level().getServer().tickRateManager().isFrozen()).fertig());
   }

   private static void melden(ServerPlayer an, String text) {
      antworten(an, new MatrixProtokoll.Schreiber(MatrixProtokoll.S_MELDUNG).t(text).fertig());
   }

   static void empfangen(ServerPlayer spieler, byte[] daten) {
      MinecraftServer server = spieler.level().getServer();
      try {
         MatrixProtokoll.Leser in = new MatrixProtokoll.Leser(daten);
         if (!istAdmin(spieler)) {
            if (SITZUNGEN.containsKey(spieler.getUUID())) {
               beenden(spieler, server);
            }
            status(spieler, false, "Keine Admin-Rechte in dieser Welt (Cheats/OP noetig).");
            return;
         }
         switch (in.typ) {
            case MatrixProtokoll.C_HALLO -> {
               int version = in.i();
               if (version != MatrixProtokoll.VERSION) {
                  status(spieler, false, "Matrix-Version passt nicht (Client " + version + ", Server " + MatrixProtokoll.VERSION + ").");
               } else {
                  status(spieler, true, "Eigene Welt - Admin bestaetigt.");
               }
            }
            case MatrixProtokoll.C_OEFFNEN -> {
               boolean einfrieren = in.bool();
               SITZUNGEN.computeIfAbsent(spieler.getUUID(), id -> new Sitzung(spieler.getAbilities().invulnerable));
               spieler.getAbilities().invulnerable = true;
               spieler.onUpdateAbilities();
               if (einfrieren) {
                  einfrieren(server, true);
               }
               status(spieler, true, "Matrix offen.");
               spielerSenden(spieler, server);
            }
            case MatrixProtokoll.C_SCHLIESSEN -> beenden(spieler, server);
            case MatrixProtokoll.C_EINFRIEREN -> {
               einfrieren(server, in.bool());
               status(spieler, true, server.tickRateManager().isFrozen() ? "Welt eingefroren." : "Welt laeuft.");
            }
            case MatrixProtokoll.C_SPIELER -> spielerSenden(spieler, server);
            case MatrixProtokoll.C_KARTE -> karteSenden(spieler, server, in);
            case MatrixProtokoll.C_AKTION -> {
               if (!SITZUNGEN.containsKey(spieler.getUUID())) {
                  return;
               }
               aktion(spieler, server, in);
            }
            default -> {
            }
         }
      } catch (Exception e) {
         GlowCubeClient.LOGGER.warn("GlowCube: Matrix-Anfrage fehlgeschlagen", e);
         melden(spieler, "Fehler: " + e.getMessage());
      }
   }

   private static void einfrieren(MinecraftServer server, boolean an) {
      boolean jetzt = server.tickRateManager().isFrozen();
      if (an && !jetzt) {
         server.tickRateManager().setFrozen(true);
         vonUnsEingefroren = true;
      } else if (!an && jetzt) {
         server.tickRateManager().setFrozen(false);
         vonUnsEingefroren = false;
      }
   }

   private static void beenden(ServerPlayer spieler, MinecraftServer server) {
      Sitzung s = SITZUNGEN.remove(spieler.getUUID());
      if (s != null) {
         spieler.getAbilities().invulnerable = s.warUnverwundbar() || spieler.isCreative() || spieler.isSpectator();
         spieler.onUpdateAbilities();
      }
      if (SITZUNGEN.isEmpty() && vonUnsEingefroren) {
         server.tickRateManager().setFrozen(false);
         vonUnsEingefroren = false;
      }
   }

   // ---------------------------------------------------------------- Spieler

   private static String dimName(Level welt) {
      return welt.dimension().identifier().toString();
   }

   private static void spielerSenden(ServerPlayer an, MinecraftServer server) {
      List<ServerPlayer> alle = server.getPlayerList().getPlayers();
      MatrixProtokoll.Schreiber out = new MatrixProtokoll.Schreiber(MatrixProtokoll.S_SPIELER).i(alle.size());
      for (ServerPlayer p : alle) {
         out.t(p.getUUID().toString()).t(p.getGameProfile().name()).t(dimName(p.level()))
            .d(p.getX()).d(p.getY()).d(p.getZ()).f(p.getHealth()).f(p.getMaxHealth());
      }
      antworten(an, out.fertig());
   }

   // ---------------------------------------------------------------- Karte

   private static ServerLevel welt(MinecraftServer server, String dim) {
      Identifier id = Identifier.tryParse(dim);
      return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
   }

   private static void karteSenden(ServerPlayer an, MinecraftServer server, MatrixProtokoll.Leser in) throws Exception {
      String dim = in.t();
      int n = Math.min(in.i(), MatrixProtokoll.MAX_CHUNKS_PRO_ANFRAGE);
      ServerLevel welt = welt(server, dim);
      if (welt == null) {
         return;
      }
      int geladen = 0;
      MatrixProtokoll.Schreiber out = new MatrixProtokoll.Schreiber(MatrixProtokoll.S_KARTE).t(dim).i(n);
      for (int k = 0; k < n; k++) {
         int cx = in.i();
         int cz = in.i();
         out.i(cx).i(cz);
         ChunkAccess chunk = welt.getChunkSource().getChunkNow(cx, cz);
         if (chunk == null && geladen < CHUNK_LADEN_PRO_ANFRAGE) {
            geladen++;
            chunk = welt.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, true);
         }
         if (chunk == null) {
            out.bool(false);
            continue;
         }
         out.bool(true);
         int[] farben = new int[256];
         short[] hoehen = new short[256];
         MutableBlockPos pos = new MutableBlockPos();
         for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
               int x = (cx << 4) + lx;
               int z = (cz << 4) + lz;
               int y = oberflaecheImChunk(welt, chunk, x, z, pos);
               int farbe = 0;
               for (int tiefe = 0; tiefe < 24 && y >= welt.getMinY(); tiefe++, y--) {
                  pos.set(x, y, z);
                  BlockState zustand = chunk.getBlockState(pos);
                  MapColor mc = zustand.getMapColor(welt, pos);
                  if (mc != MapColor.NONE) {
                     farbe = mc.col;
                     if (!zustand.getFluidState().isEmpty()) {
                        int wasser = 0;
                        MutableBlockPos drunter = new MutableBlockPos(x, y - 1, z);
                        while (wasser < 12 && !chunk.getBlockState(drunter).getFluidState().isEmpty()) {
                           wasser++;
                           drunter.move(0, -1, 0);
                        }
                        int f = 255 - wasser * 9;
                        farbe = (farbe >> 16 & 255) * f / 255 << 16 | (farbe >> 8 & 255) * f / 255 << 8 | (farbe & 255) * f / 255;
                     }
                     break;
                  }
               }
               farben[lz * 16 + lx] = farbe & 0xFFFFFF;
               hoehen[lz * 16 + lx] = (short)y;
            }
         }
         for (int f : farben) {
            out.i(f);
         }
         for (short h : hoehen) {
            out.s(h);
         }
      }
      antworten(an, out.fertig());
   }

   /** Oberste sichtbare Hoehe; im Nether (Decke) die erste Flaeche unter dem Dach. */
   private static int oberflaecheImChunk(ServerLevel welt, ChunkAccess chunk, int x, int z, MutableBlockPos pos) {
      if (welt.dimensionType().hasCeiling()) {
         int y = Math.min(welt.getMaxY(), welt.getMinY() + welt.dimensionType().logicalHeight()) - 2;
         boolean luft = false;
         for (; y > welt.getMinY(); y--) {
            pos.set(x, y, z);
            boolean istLuft = chunk.getBlockState(pos).isAir();
            if (luft && !istLuft) {
               return y;
            }
            luft = luft || istLuft;
         }
         return welt.getMinY();
      }
      return chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
   }

   private static int oberflaeche(ServerLevel welt, int x, int z) {
      ChunkAccess chunk = welt.getChunk(x >> 4, z >> 4);
      return oberflaecheImChunk(welt, chunk, x, z, new MutableBlockPos());
   }

   // ---------------------------------------------------------------- Aktionen

   private static void aktion(ServerPlayer admin, MinecraftServer server, MatrixProtokoll.Leser in) throws Exception {
      int werkzeug = in.b();
      String dim = in.t();
      double x = in.d();
      double y = in.d();
      double z = in.d();
      String ziel = in.t();
      int radius = Math.max(0, Math.min(in.i(), MatrixProtokoll.MAX_RADIUS));
      float staerke = in.f();
      String block = in.t();

      Entity zielWesen = null;
      if (!ziel.isEmpty()) {
         zielWesen = server.getPlayerList().getPlayer(UUID.fromString(ziel));
      }
      ServerLevel welt = zielWesen != null ? (ServerLevel)zielWesen.level() : welt(server, dim);
      if (welt == null) {
         return;
      }
      int bx = (int)Math.floor(x);
      int bz = (int)Math.floor(z);
      if (!welt.getWorldBorder().isWithinBounds(new BlockPos(bx, 0, bz))) {
         melden(admin, "Ausserhalb der Weltgrenze.");
         return;
      }
      int boden = zielWesen != null ? zielWesen.getBlockY() - 1 : oberflaeche(welt, bx, bz);
      Vec3 punkt = zielWesen != null ? zielWesen.position() : new Vec3(bx + 0.5, boden + 1, bz + 0.5);

      switch (werkzeug) {
         case MatrixProtokoll.W_SCHWERT -> schwert(admin, welt, punkt, zielWesen, staerke);
         case MatrixProtokoll.W_BLOCK -> {
            Optional<Block> b = BuiltInRegistries.BLOCK.getOptional(Identifier.tryParse(block));
            BlockState zustand = b.map(Block::defaultBlockState).orElse(Blocks.STONE.defaultBlockState());
            if (zustand.isAir()) {
               melden(admin, "Unbekannter Block: " + block);
               return;
            }
            Deque<long[]> spalten = new ArrayDeque<>();
            for (int dx = -radius; dx <= radius; dx++) {
               for (int dz = -radius; dz <= radius; dz++) {
                  if (dx * dx + dz * dz <= radius * radius + radius) {
                     int sy = oberflaeche(welt, bx + dx, bz + dz) + 1;
                     spalten.add(new long[]{bx + dx, bz + dz, sy, sy});
                  }
               }
            }
            AUFTRAEGE.add(new Auftrag(welt, spalten, Integer.MIN_VALUE, zustand));
            welt.playSound(null, punkt.x, punkt.y, punkt.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 1.6F);
            melden(admin, "Block gesetzt: " + BuiltInRegistries.BLOCK.getKey(zustand.getBlock()).getPath());
         }
         case MatrixProtokoll.W_TNT -> {
            float kraft = Math.max(1.0F, Math.min(staerke, 20.0F));
            welt.explode(null, punkt.x, boden + 1.0, punkt.z, kraft, Level.ExplosionInteraction.TNT);
            melden(admin, "TNT gezuendet (Staerke " + (int)kraft + ")");
         }
         case MatrixProtokoll.W_ABTRAGEN -> {
            int r = Math.max(1, radius);
            int unten = Integer.MAX_VALUE;
            for (int i = 0; i < 24; i++) {
               double w = Math.PI * 2 * i / 24;
               unten = Math.min(unten, oberflaeche(welt, bx + (int)Math.round(Math.cos(w) * r), bz + (int)Math.round(Math.sin(w) * r)));
            }
            Deque<long[]> spalten = new ArrayDeque<>();
            for (int dx = -r; dx <= r; dx++) {
               for (int dz = -r; dz <= r; dz++) {
                  if (dx * dx + dz * dz <= r * r + r) {
                     int oben = oberflaeche(welt, bx + dx, bz + dz);
                     if (oben > unten) {
                        spalten.add(new long[]{bx + dx, bz + dz, oben, unten + 1});
                     }
                  }
               }
            }
            AUFTRAEGE.add(new Auftrag(welt, spalten, unten + 1, Blocks.AIR.defaultBlockState()));
            melden(admin, "Abtragen bis Hoehe " + (unten + 1) + " (" + spalten.size() + " Spalten)");
         }
         case MatrixProtokoll.W_ANHEBEN -> {
            int r = Math.max(1, Math.min(radius, MatrixProtokoll.MAX_RADIUS_ANHEBEN));
            float schub = Math.max(0.3F, Math.min(staerke / 5.0F, 3.0F));
            int anzahl = 0;
            for (int dx = -r; dx <= r; dx++) {
               for (int dz = -r; dz <= r; dz++) {
                  if (dx * dx + dz * dz > r * r + r) {
                     continue;
                  }
                  int oben = oberflaeche(welt, bx + dx, bz + dz);
                  for (int t = 0; t < 3; t++) {
                     BlockPos p = new BlockPos(bx + dx, oben - t, bz + dz);
                     BlockState zustand = welt.getBlockState(p);
                     if (zustand.isAir() || zustand.getDestroySpeed(welt, p) < 0.0F || zustand.hasBlockEntity()) {
                        continue;
                     }
                     FallingBlockEntity fb = FallingBlockEntity.fall(welt, p, zustand);
                     fb.setDeltaMovement(0.0, schub + welt.getRandom().nextFloat() * 0.25F + t * 0.08F, 0.0);
                     fb.needsSync = true;
                     anzahl++;
                  }
               }
            }
            welt.playSound(null, punkt.x, punkt.y, punkt.z, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.0F, 0.6F);
            melden(admin, anzahl + " Bloecke angehoben");
         }
         case MatrixProtokoll.W_BLITZ -> {
            LightningBolt blitz = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(welt, EntitySpawnReason.TRIGGERED);
            if (blitz != null) {
               blitz.snapTo(punkt.x, zielWesen != null ? punkt.y : boden + 1.0, punkt.z);
               welt.addFreshEntity(blitz);
            }
            melden(admin, "Blitz!");
         }
         case MatrixProtokoll.W_TELEPORT -> {
            double ty = zielWesen != null ? punkt.y : boden + 1.0;
            admin.teleportTo(welt, punkt.x, ty, punkt.z, Set.of(), admin.getYRot(), admin.getXRot(), true);
            melden(admin, "Teleportiert nach " + (int)punkt.x + " " + (int)ty + " " + (int)punkt.z);
         }
         case MatrixProtokoll.W_HOLEN -> {
            if (zielWesen instanceof ServerPlayer p && p != admin) {
               p.teleportTo((ServerLevel)admin.level(), admin.getX(), admin.getY(), admin.getZ(), Set.of(), p.getYRot(), p.getXRot(), true);
               melden(admin, p.getGameProfile().name() + " geholt");
            } else {
               melden(admin, "Zum Holen auf einen Spieler klicken.");
            }
         }
         default -> {
         }
      }
      spielerSenden(admin, server);
   }

   /** Ein schwebendes Schwert erscheint kurz und schlaegt genau an dieser Stelle zu. */
   private static void schwert(ServerPlayer admin, ServerLevel welt, Vec3 punkt, Entity zielWesen, float staerke) {
      List<Entity> opfer = new ArrayList<>();
      if (zielWesen != null) {
         opfer.add(zielWesen);
      } else {
         AABB bereich = new AABB(punkt.x - 1.5, punkt.y - 1.5, punkt.z - 1.5, punkt.x + 1.5, punkt.y + 2.5, punkt.z + 1.5);
         opfer.addAll(welt.getEntities((Entity)null, bereich, e -> e instanceof LivingEntity && e != admin && e.isAlive()));
      }
      Vec3 ort = zielWesen != null ? zielWesen.position() : punkt;
      Display.ItemDisplay schwert = new Display.ItemDisplay(net.minecraft.world.entity.EntityTypes.ITEM_DISPLAY, welt);
      schwert.snapTo(ort.x, ort.y + 1.0, ort.z);
      ((ItemDisplayAccessor)schwert).glowcube$setItemStack(new ItemStack(Items.NETHERITE_SWORD));
      DisplayAccessor d = (DisplayAccessor)schwert;
      d.glowcube$setBillboard(Display.BillboardConstraints.VERTICAL);
      d.glowcube$setTransformation(new Transformation(new Vector3f(0.0F, 0.9F, 0.0F),
         new Quaternionf().rotateZ((float)Math.toRadians(-135)), new Vector3f(2.2F), new Quaternionf()));
      welt.addFreshEntity(schwert);
      ANZEIGEN.add(new Anzeige(schwert, tick + 7, tick + 1));

      for (Entity e : opfer) {
         if (staerke <= 0.0F) {
            e.kill(welt);
         } else {
            e.hurtServer(welt, welt.damageSources().magic(), staerke);
         }
      }
      welt.sendParticles(ParticleTypes.SWEEP_ATTACK, ort.x, ort.y + 1.0, ort.z, 3, 0.4, 0.2, 0.4, 0.0);
      welt.sendParticles(ParticleTypes.CRIT, ort.x, ort.y + 1.0, ort.z, 12, 0.3, 0.5, 0.3, 0.2);
      welt.playSound(null, ort.x, ort.y, ort.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.8F);
      melden(admin, opfer.isEmpty() ? "Schwert trifft ins Leere" : "Schwert trifft " + opfer.size() + (opfer.size() == 1 ? " Ziel" : " Ziele"));
   }

   // ---------------------------------------------------------------- Tick

   private static void tick(MinecraftServer server) {
      tick++;
      for (Iterator<Anzeige> it = ANZEIGEN.iterator(); it.hasNext(); ) {
         Anzeige a = it.next();
         if (tick == a.umschwingenBei() && !a.schwert().isRemoved()) {
            DisplayAccessor d = (DisplayAccessor)a.schwert();
            d.glowcube$setInterpolationDelay(0);
            d.glowcube$setInterpolationDuration(3);
            d.glowcube$setTransformation(new Transformation(new Vector3f(0.0F, -0.2F, 0.0F),
               new Quaternionf().rotateZ((float)Math.toRadians(-20)), new Vector3f(2.2F), new Quaternionf()));
         }
         if (tick >= a.entfernenBei()) {
            a.schwert().discard();
            it.remove();
         }
      }

      int budget = BLOECKE_PRO_TICK;
      while (budget > 0 && !AUFTRAEGE.isEmpty()) {
         Auftrag auftrag = AUFTRAEGE.peek();
         MutableBlockPos pos = new MutableBlockPos();
         while (budget > 0 && !auftrag.spalten().isEmpty()) {
            long[] s = auftrag.spalten().poll();
            for (long y = s[2]; y >= s[3]; y--) {
               pos.set((int)s[0], (int)y, (int)s[1]);
               if (auftrag.welt().getBlockState(pos) != auftrag.neu()) {
                  auftrag.welt().setBlock(pos, auftrag.neu(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
               }
               budget--;
            }
         }
         if (auftrag.spalten().isEmpty()) {
            AUFTRAEGE.poll();
         }
      }
   }
}
