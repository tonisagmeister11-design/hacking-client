package de.adminfield.matrix;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Matrix-Kanal fuer den GlowCube-Client (Matrix-Hack). Gleiches Protokoll wie im Client
 * (net.glowcube.client.matrix.MatrixProtokoll). Jede Nachricht wird neu geprueft:
 * nur OPs mit der Berechtigung adminfield.matrix duerfen etwas tun.
 */
public final class MatrixKanal implements PluginMessageListener, Listener {
   public static final String KANAL = "adminfield:matrix";
   public static final String RECHT = "adminfield.matrix";
   private static final int VERSION = 1;
   private static final int C_HALLO = 1, C_OEFFNEN = 2, C_SCHLIESSEN = 3, C_SPIELER = 4, C_KARTE = 5, C_AKTION = 6, C_EINFRIEREN = 7;
   private static final int S_STATUS = 1, S_SPIELER = 4, S_KARTE = 5, S_MELDUNG = 6;
   private static final int W_SCHWERT = 1, W_BLOCK = 2, W_TNT = 3, W_ABTRAGEN = 4, W_ANHEBEN = 5, W_BLITZ = 6, W_TELEPORT = 7, W_HOLEN = 8;
   private static final int MAX_RADIUS = 32, MAX_RADIUS_ANHEBEN = 10, MAX_CHUNKS = 16, CHUNK_LADEN = 8, BLOECKE_PRO_TICK = 30000;

   private record Auftrag(World welt, Deque<int[]> spalten, BlockData neu) {
   }

   private static MatrixKanal instanz;
   private final JavaPlugin plugin;
   private final Map<UUID, Boolean> sitzungen = new HashMap<>();
   private final Deque<Auftrag> auftraege = new ArrayDeque<>();
   private boolean vonUnsEingefroren;
   private BukkitTask arbeiter;

   private MatrixKanal(JavaPlugin plugin) {
      this.plugin = plugin;
   }

   public static void start(JavaPlugin plugin) {
      instanz = new MatrixKanal(plugin);
      Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, KANAL);
      Bukkit.getMessenger().registerIncomingPluginChannel(plugin, KANAL, instanz);
      Bukkit.getPluginManager().registerEvents(instanz, plugin);
      instanz.arbeiter = Bukkit.getScheduler().runTaskTimer(plugin, instanz::tick, 1L, 1L);
   }

   public static void stop(JavaPlugin plugin) {
      if (instanz == null) {
         return;
      }
      for (UUID id : new ArrayList<>(instanz.sitzungen.keySet())) {
         Player p = Bukkit.getPlayer(id);
         if (p != null) {
            instanz.beenden(p);
         }
      }
      if (instanz.vonUnsEingefroren) {
         Bukkit.getServerTickManager().setFrozen(false);
      }
      if (instanz.arbeiter != null) {
         instanz.arbeiter.cancel();
      }
      Bukkit.getMessenger().unregisterIncomingPluginChannel(plugin, KANAL);
      Bukkit.getMessenger().unregisterOutgoingPluginChannel(plugin, KANAL);
      instanz = null;
   }

   // ------------------------------------------------------------ Protokoll

   private static final class Aus {
      private final ByteArrayOutputStream puffer = new ByteArrayOutputStream();
      private final DataOutputStream out = new DataOutputStream(this.puffer);

      Aus(int typ) {
         this.b(typ);
      }

      Aus b(int v) { try { this.out.writeByte(v); } catch (IOException e) { throw new IllegalStateException(e); } return this; }
      Aus bool(boolean v) { try { this.out.writeBoolean(v); } catch (IOException e) { throw new IllegalStateException(e); } return this; }
      Aus i(int v) { try { this.out.writeInt(v); } catch (IOException e) { throw new IllegalStateException(e); } return this; }
      Aus s(int v) { try { this.out.writeShort(v); } catch (IOException e) { throw new IllegalStateException(e); } return this; }
      Aus f(float v) { try { this.out.writeFloat(v); } catch (IOException e) { throw new IllegalStateException(e); } return this; }
      Aus d(double v) { try { this.out.writeDouble(v); } catch (IOException e) { throw new IllegalStateException(e); } return this; }
      Aus t(String v) { try { this.out.writeUTF(v); } catch (IOException e) { throw new IllegalStateException(e); } return this; }

      byte[] fertig() {
         return this.puffer.toByteArray();
      }
   }

   private void senden(Player an, Aus aus) {
      an.sendPluginMessage(this.plugin, KANAL, aus.fertig());
   }

   private void status(Player an, boolean erlaubt, String text) {
      this.senden(an, new Aus(S_STATUS).bool(erlaubt).t(text).bool(Bukkit.getServerTickManager().isFrozen()));
   }

   private void melden(Player an, String text) {
      this.senden(an, new Aus(S_MELDUNG).t(text));
   }

   private static boolean istAdmin(Player p) {
      return p.isOp() && p.hasPermission(RECHT);
   }

   @Override
   public void onPluginMessageReceived(String kanal, Player spieler, byte[] daten) {
      if (!KANAL.equals(kanal)) {
         return;
      }
      try {
         DataInputStream in = new DataInputStream(new ByteArrayInputStream(daten));
         int typ = in.readByte();
         if (!istAdmin(spieler)) {
            if (this.sitzungen.containsKey(spieler.getUniqueId())) {
               this.beenden(spieler);
            }
            this.status(spieler, false, "Keine Admin-Rechte (OP + adminfield.matrix noetig).");
            return;
         }
         switch (typ) {
            case C_HALLO -> {
               int v = in.readInt();
               if (v != VERSION) {
                  this.status(spieler, false, "Matrix-Version passt nicht (Client " + v + ", Server " + VERSION + ").");
               } else {
                  this.status(spieler, true, "AdminField - Admin bestaetigt.");
               }
            }
            case C_OEFFNEN -> {
               boolean einfrieren = in.readBoolean();
               this.sitzungen.putIfAbsent(spieler.getUniqueId(), spieler.isInvulnerable());
               spieler.setInvulnerable(true);
               if (einfrieren) {
                  this.einfrieren(true);
               }
               this.status(spieler, true, "Matrix offen.");
               this.spielerSenden(spieler);
               this.plugin.getLogger().info("Matrix geoeffnet von " + spieler.getName());
            }
            case C_SCHLIESSEN -> this.beenden(spieler);
            case C_EINFRIEREN -> {
               this.einfrieren(in.readBoolean());
               this.status(spieler, true, Bukkit.getServerTickManager().isFrozen() ? "Welt eingefroren." : "Welt laeuft.");
            }
            case C_SPIELER -> this.spielerSenden(spieler);
            case C_KARTE -> this.karte(spieler, in);
            case C_AKTION -> {
               if (this.sitzungen.containsKey(spieler.getUniqueId())) {
                  this.aktion(spieler, in);
               }
            }
            default -> {
            }
         }
      } catch (Exception e) {
         this.plugin.getLogger().warning("Matrix-Anfrage fehlgeschlagen: " + e);
         this.melden(spieler, "Fehler: " + e.getMessage());
      }
   }

   private void einfrieren(boolean an) {
      boolean jetzt = Bukkit.getServerTickManager().isFrozen();
      if (an != jetzt) {
         Bukkit.getServerTickManager().setFrozen(an);
         this.vonUnsEingefroren = an;
      }
   }

   private void beenden(Player spieler) {
      Boolean war = this.sitzungen.remove(spieler.getUniqueId());
      if (war != null) {
         spieler.setInvulnerable(war);
      }
      if (this.sitzungen.isEmpty() && this.vonUnsEingefroren) {
         Bukkit.getServerTickManager().setFrozen(false);
         this.vonUnsEingefroren = false;
      }
   }

   @EventHandler
   public void beimVerlassen(PlayerQuitEvent e) {
      if (this.sitzungen.containsKey(e.getPlayer().getUniqueId())) {
         this.beenden(e.getPlayer());
      }
   }

   // ------------------------------------------------------------ Spieler und Karte

   private static String dim(World w) {
      return w.getKey().toString();
   }

   private void spielerSenden(Player an) {
      Collection<? extends Player> alle = Bukkit.getOnlinePlayers();
      Aus out = new Aus(S_SPIELER).i(alle.size());
      for (Player p : alle) {
         Location l = p.getLocation();
         double max = p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH) != null ? p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue() : 20.0;
         out.t(p.getUniqueId().toString()).t(p.getName()).t(dim(p.getWorld())).d(l.getX()).d(l.getY()).d(l.getZ()).f((float)p.getHealth()).f((float)max);
      }
      this.senden(an, out);
   }

   private static World welt(String dim) {
      NamespacedKey k = NamespacedKey.fromString(dim);
      return k == null ? null : Bukkit.getWorld(k);
   }

   private void karte(Player an, DataInputStream in) throws IOException {
      String dim = in.readUTF();
      int n = Math.min(in.readInt(), MAX_CHUNKS);
      World w = welt(dim);
      if (w == null) {
         return;
      }
      boolean decke = w.getEnvironment() == World.Environment.NETHER;
      int geladen = 0;
      Aus out = new Aus(S_KARTE).t(dim).i(n);
      for (int k = 0; k < n; k++) {
         int cx = in.readInt();
         int cz = in.readInt();
         out.i(cx).i(cz);
         boolean da = w.isChunkLoaded(cx, cz);
         if (!da && geladen < CHUNK_LADEN && w.isChunkGenerated(cx, cz)) {
            geladen++;
            da = true;
         }
         if (!da) {
            out.bool(false);
            continue;
         }
         ChunkSnapshot snap = w.getChunkAt(cx, cz).getChunkSnapshot(true, false, false);
         out.bool(true);
         int[] farben = new int[256];
         short[] hoehen = new short[256];
         for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
               int y = decke ? netherOben(snap, lx, lz, w) : Math.min(w.getMaxHeight() - 1, snap.getHighestBlockYAt(lx, lz));
               int farbe = 0;
               for (int t = 0; t < 26 && y >= w.getMinHeight(); t++, y--) {
                  BlockData b = snap.getBlockData(lx, y, lz);
                  if (b.getMaterial().isAir()) {
                     continue;
                  }
                  farbe = b.getMapColor().asRGB();
                  if (farbe == 0) {
                     continue;
                  }
                  if (b.getMaterial() == Material.WATER || b.getMaterial() == Material.LAVA) {
                     int tief = 0;
                     while (tief < 12 && y - tief - 1 >= w.getMinHeight() && snap.getBlockType(lx, y - tief - 1, lz) == b.getMaterial()) {
                        tief++;
                     }
                     int f = 255 - tief * 9;
                     farbe = (farbe >> 16 & 255) * f / 255 << 16 | (farbe >> 8 & 255) * f / 255 << 8 | (farbe & 255) * f / 255;
                  }
                  break;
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
      this.senden(an, out);
   }

   private static int netherOben(ChunkSnapshot snap, int lx, int lz, World w) {
      boolean luft = false;
      for (int y = Math.min(w.getMaxHeight() - 1, 125); y > w.getMinHeight(); y--) {
         boolean istLuft = snap.getBlockType(lx, y, lz).isAir();
         if (luft && !istLuft) {
            return y;
         }
         luft = luft || istLuft;
      }
      return w.getMinHeight();
   }

   private static int oberflaeche(World w, int x, int z) {
      if (w.getEnvironment() == World.Environment.NETHER) {
         boolean luft = false;
         for (int y = Math.min(w.getMaxHeight() - 1, 125); y > w.getMinHeight(); y--) {
            boolean istLuft = w.getBlockAt(x, y, z).getType().isAir();
            if (luft && !istLuft) {
               return y;
            }
            luft = luft || istLuft;
         }
         return w.getMinHeight();
      }
      return w.getHighestBlockYAt(x, z, HeightMap.WORLD_SURFACE);
   }

   // ------------------------------------------------------------ Aktionen

   private void aktion(Player admin, DataInputStream in) throws IOException {
      int werkzeug = in.readByte();
      String dim = in.readUTF();
      double x = in.readDouble();
      in.readDouble();
      double z = in.readDouble();
      String ziel = in.readUTF();
      int radius = Math.max(0, Math.min(in.readInt(), MAX_RADIUS));
      float staerke = in.readFloat();
      String block = in.readUTF();

      Player zielSpieler = ziel.isEmpty() ? null : Bukkit.getPlayer(UUID.fromString(ziel));
      World w = zielSpieler != null ? zielSpieler.getWorld() : welt(dim);
      if (w == null) {
         return;
      }
      int bx = (int)Math.floor(x);
      int bz = (int)Math.floor(z);
      if (!w.getWorldBorder().isInside(new Location(w, bx, 0, bz))) {
         this.melden(admin, "Ausserhalb der Weltgrenze.");
         return;
      }
      int boden = zielSpieler != null ? zielSpieler.getLocation().getBlockY() - 1 : oberflaeche(w, bx, bz);
      Location punkt = zielSpieler != null ? zielSpieler.getLocation() : new Location(w, bx + 0.5, boden + 1, bz + 0.5);

      switch (werkzeug) {
         case W_SCHWERT -> this.schwert(admin, w, punkt, zielSpieler, staerke);
         case W_BLOCK -> {
            Material m = Material.matchMaterial(block);
            if (m == null || !m.isBlock() || m.isAir()) {
               this.melden(admin, "Unbekannter Block: " + block);
               return;
            }
            Deque<int[]> spalten = new ArrayDeque<>();
            for (int dx = -radius; dx <= radius; dx++) {
               for (int dz = -radius; dz <= radius; dz++) {
                  if (dx * dx + dz * dz <= radius * radius + radius) {
                     int sy = oberflaeche(w, bx + dx, bz + dz) + 1;
                     spalten.add(new int[]{bx + dx, bz + dz, sy, sy});
                  }
               }
            }
            this.auftraege.add(new Auftrag(w, spalten, m.createBlockData()));
            w.playSound(punkt, Sound.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 0.4F, 1.6F);
            this.melden(admin, "Block gesetzt: " + m.getKey().getKey());
         }
         case W_TNT -> {
            float kraft = Math.max(1.0F, Math.min(staerke, 20.0F));
            w.createExplosion(new Location(w, punkt.getX(), boden + 1.0, punkt.getZ()), kraft, false, true);
            this.melden(admin, "TNT gezuendet (Staerke " + (int)kraft + ")");
         }
         case W_ABTRAGEN -> {
            int r = Math.max(1, radius);
            int unten = Integer.MAX_VALUE;
            for (int i = 0; i < 24; i++) {
               double wi = Math.PI * 2 * i / 24;
               unten = Math.min(unten, oberflaeche(w, bx + (int)Math.round(Math.cos(wi) * r), bz + (int)Math.round(Math.sin(wi) * r)));
            }
            Deque<int[]> spalten = new ArrayDeque<>();
            for (int dx = -r; dx <= r; dx++) {
               for (int dz = -r; dz <= r; dz++) {
                  if (dx * dx + dz * dz <= r * r + r) {
                     int oben = oberflaeche(w, bx + dx, bz + dz);
                     if (oben > unten) {
                        spalten.add(new int[]{bx + dx, bz + dz, oben, unten + 1});
                     }
                  }
               }
            }
            this.auftraege.add(new Auftrag(w, spalten, Material.AIR.createBlockData()));
            this.melden(admin, "Abtragen bis Hoehe " + (unten + 1) + " (" + spalten.size() + " Spalten)");
         }
         case W_ANHEBEN -> {
            int r = Math.max(1, Math.min(radius, MAX_RADIUS_ANHEBEN));
            double schub = Math.max(0.3, Math.min(staerke / 5.0, 3.0));
            int anzahl = 0;
            for (int dx = -r; dx <= r; dx++) {
               for (int dz = -r; dz <= r; dz++) {
                  if (dx * dx + dz * dz > r * r + r) {
                     continue;
                  }
                  int oben = oberflaeche(w, bx + dx, bz + dz);
                  for (int t = 0; t < 3; t++) {
                     Block b = w.getBlockAt(bx + dx, oben - t, bz + dz);
                     Material m = b.getType();
                     if (m.isAir() || m.getHardness() < 0.0F || b.getState() instanceof org.bukkit.block.TileState) {
                        continue;
                     }
                     BlockData daten = b.getBlockData();
                     b.setType(Material.AIR, false);
                     FallingBlock fb = w.spawnFallingBlock(b.getLocation().add(0.5, 0.0, 0.5), daten);
                     fb.setDropItem(false);
                     fb.setVelocity(new Vector(0.0, schub + Math.random() * 0.25 + t * 0.08, 0.0));
                     anzahl++;
                  }
               }
            }
            w.playSound(punkt, Sound.BLOCK_PISTON_EXTEND, SoundCategory.BLOCKS, 1.0F, 0.6F);
            this.melden(admin, anzahl + " Bloecke angehoben");
         }
         case W_BLITZ -> {
            w.strikeLightning(zielSpieler != null ? punkt : new Location(w, punkt.getX(), boden + 1.0, punkt.getZ()));
            this.melden(admin, "Blitz!");
         }
         case W_TELEPORT -> {
            Location ziel2 = zielSpieler != null ? punkt.clone() : new Location(w, punkt.getX(), boden + 1.0, punkt.getZ());
            ziel2.setYaw(admin.getLocation().getYaw());
            ziel2.setPitch(admin.getLocation().getPitch());
            admin.teleport(ziel2);
            this.melden(admin, "Teleportiert nach " + ziel2.getBlockX() + " " + ziel2.getBlockY() + " " + ziel2.getBlockZ());
         }
         case W_HOLEN -> {
            if (zielSpieler != null && zielSpieler != admin) {
               zielSpieler.teleport(admin.getLocation());
               this.melden(admin, zielSpieler.getName() + " geholt");
            } else {
               this.melden(admin, "Zum Holen auf einen Spieler klicken.");
            }
         }
         default -> {
         }
      }
      this.spielerSenden(admin);
   }

   /** Ein schwebendes Schwert erscheint kurz und schlaegt genau an dieser Stelle zu. */
   private void schwert(Player admin, World w, Location punkt, Player zielSpieler, float staerke) {
      List<LivingEntity> opfer = new ArrayList<>();
      if (zielSpieler != null) {
         opfer.add(zielSpieler);
      } else {
         for (Entity e : w.getNearbyEntities(punkt.clone().add(0, 0.5, 0), 1.5, 2.0, 1.5)) {
            if (e instanceof LivingEntity le && e != admin && !e.isDead()) {
               opfer.add(le);
            }
         }
      }
      Location ort = punkt.clone().add(0, 1.0, 0);
      ort.setYaw(0);
      ort.setPitch(0);
      ItemDisplay schwert = w.spawn(ort, ItemDisplay.class, d -> {
         d.setItemStack(new ItemStack(Material.NETHERITE_SWORD));
         d.setBillboard(Display.Billboard.VERTICAL);
         d.setPersistent(false);
         d.setTransformation(new Transformation(new Vector3f(0.0F, 0.9F, 0.0F),
            new Quaternionf().rotateZ((float)Math.toRadians(-135)), new Vector3f(2.2F), new Quaternionf()));
      });
      Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
         if (schwert.isValid()) {
            schwert.setInterpolationDelay(0);
            schwert.setInterpolationDuration(3);
            schwert.setTransformation(new Transformation(new Vector3f(0.0F, -0.2F, 0.0F),
               new Quaternionf().rotateZ((float)Math.toRadians(-20)), new Vector3f(2.2F), new Quaternionf()));
         }
      }, 1L);
      Bukkit.getScheduler().runTaskLater(this.plugin, schwert::remove, 7L);

      for (LivingEntity e : opfer) {
         if (staerke <= 0.0F) {
            e.setHealth(0.0);
         } else {
            e.damage(staerke);
         }
      }
      w.spawnParticle(Particle.SWEEP_ATTACK, ort, 3, 0.4, 0.2, 0.4, 0.0);
      w.spawnParticle(Particle.CRIT, ort, 12, 0.3, 0.5, 0.3, 0.2);
      w.playSound(ort, Sound.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0F, 0.8F);
      this.melden(admin, opfer.isEmpty() ? "Schwert trifft ins Leere" : "Schwert trifft " + opfer.size() + (opfer.size() == 1 ? " Ziel" : " Ziele"));
   }

   private void tick() {
      int budget = BLOECKE_PRO_TICK;
      while (budget > 0 && !this.auftraege.isEmpty()) {
         Auftrag a = this.auftraege.peek();
         while (budget > 0 && !a.spalten().isEmpty()) {
            int[] s = a.spalten().poll();
            for (int y = s[2]; y >= s[3]; y--) {
               Block b = a.welt().getBlockAt(s[0], y, s[1]);
               if (!b.getBlockData().equals(a.neu())) {
                  b.setBlockData(a.neu(), false);
               }
               budget--;
            }
         }
         if (a.spalten().isEmpty()) {
            this.auftraege.poll();
         }
      }
   }
}
