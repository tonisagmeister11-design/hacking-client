package net.glowcube.client.module.world;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.integration.SeedBridge;
import net.glowcube.client.render.Netz;
import net.glowcube.client.render.WeltRender;
import net.glowcube.client.util.Erz;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.WorldgenRandom.Algorithm;
import net.minecraft.world.phys.AABB;

public final class OreSim extends Module {
   private final NumberSetting umkreis = this.register(new NumberSetting("Chunk-Umkreis", "Wie viele Chunks weit gerechnet wird", 5.0, 1.0, 10.0, 1.0));
   private final ModeSetting luftpruefung = this.register(
      new ModeSetting("Luftpruefung", "Gegen die geladene Welt pruefen, statt blind zu rechnen", "Beim Laden", "Beim Laden", "Aus")
   );
   private final NumberSetting hoechstens = this.register(
      new NumberSetting("Hoechstens", "Wie viele Bloecke gleichzeitig gezeichnet werden", 4000.0, 200.0, 40000.0, 200.0)
   );
   private final Map<Erz.Art, BooleanSetting> arten = new EnumMap<>(Erz.Art.class);
   private final Map<Long, Map<Erz.Art, Set<BlockPos>>> proChunk = new ConcurrentHashMap<>();
   private Map<ResourceKey<Biome>, List<Erz>> verzeichnis;
   private Long seedInBenutzung;
   private boolean erzGemeldet;

   public OreSim() {
      super("OreSim", "Rechnet aus dem Weltseed, wo die Erze liegen", Category.WORLD, 18);

      for (Erz.Art art : Erz.Art.values()) {
         this.arten.put(art, this.register(new BooleanSetting(art.bezeichnung(), art.bezeichnung() + " zeigen", true)));
      }
   }

   @Override
   public void onEnable() {
      if (this.seed() == null) {
         this.melde("Kein Seed bekannt. SeedHunt (B) sucht einen, oder /glowcube seed <zahl>.");
         this.setEnabled(false);
      } else {
         this.neuAufbauen();
      }
   }

   @Override
   public void onDisable() {
      this.proChunk.clear();
      this.verzeichnis = null;
      this.seedInBenutzung = null;
   }

   private Long seed() {
      return SeedBridge.seed();
   }

   private void melde(String text) {
      if (this.inGame()) {
         Netz.nachricht(Component.literal("[GlowCube] " + text), false);
      }
   }

   private void neuAufbauen() {
      Long seed = this.seed();
      if (seed != null && this.inGame()) {
         this.seedInBenutzung = seed;
         this.proChunk.clear();
         this.erzGemeldet = false;
         this.melde("Erztabelle wird aufgebaut - einen Moment.");

         try {
            this.verzeichnis = Erz.verzeichnis(this.dimensionsName());
            this.melde("Bereit. Seed " + seed + ", " + this.verzeichnis.size() + " Biome.");
         } catch (Throwable var3) {
            GlowCubeClient.LOGGER.error("OreSim: Verzeichnis liess sich nicht bauen", var3);
            this.melde("Die Erztabelle liess sich nicht lesen - siehe Protokoll.");
            this.setEnabled(false);
         }
      }
   }

   private String dimensionsName() {
      ResourceKey<Level> welt = this.level().dimension();
      if (welt.equals(Level.NETHER)) {
         return "nether";
      } else {
         return welt.equals(Level.END) ? "end" : "overworld";
      }
   }

   @Override
   public void onTick() {
      if (this.inGame()) {
         Long seed = this.seed();
         if (seed != null) {
            if (seed.equals(this.seedInBenutzung) && this.verzeichnis != null) {
               ChunkPos mitte = this.player().chunkPosition();
               int weite = this.umkreis.getInt();
               int gerechnet = 0;

               for (int dx = -weite; dx <= weite && gerechnet < 2; dx++) {
                  for (int dz = -weite; dz <= weite && gerechnet < 2; dz++) {
                     long schluessel = Netz.chunkAlsLong(Netz.chunkX(mitte) + dx, Netz.chunkZ(mitte) + dz);
                     if (!this.proChunk.containsKey(schluessel) && this.level().getChunkSource().hasChunk(Netz.chunkX(mitte) + dx, Netz.chunkZ(mitte) + dz)) {
                        this.rechnen(this.level().getChunk(Netz.chunkX(mitte) + dx, Netz.chunkZ(mitte) + dz));
                        gerechnet++;
                     }
                  }
               }

               int grenze = weite + 3;
               this.proChunk.keySet().removeIf(schluesselx -> {
                  int cx = ChunkPos.getX(schluesselx);
                  int cz = ChunkPos.getZ(schluesselx);
                  return Math.abs(cx - Netz.chunkX(mitte)) > grenze || Math.abs(cz - Netz.chunkZ(mitte)) > grenze;
               });
               if (!this.erzGemeldet) {
                  int summe = 0;

                  for (Map<Erz.Art, Set<BlockPos>> chunk : this.proChunk.values()) {
                     for (Set<BlockPos> stellen : chunk.values()) {
                        summe += stellen.size();
                     }
                  }

                  if (summe > 0) {
                     this.erzGemeldet = true;
                     this.melde(summe + " Erzbloecke berechnet und markiert (Seed " + seed + ").");
                  }
               }
            } else {
               this.neuAufbauen();
            }
         }
      }
   }

   private void rechnen(ChunkAccess chunk) {
      ChunkPos pos = chunk.getPos();
      long schluessel = Netz.chunkAlsLong(pos);
      if (!this.proChunk.containsKey(schluessel)) {
         Set<Erz> moegliche = new HashSet<>();

         for (List<Erz> liste : this.verzeichnis.values()) {
            moegliche.addAll(liste);
         }

         int chunkX = Netz.chunkX(pos) << 4;
         int chunkZ = Netz.chunkZ(pos) << 4;
         WorldgenRandom zufall = new WorldgenRandom(Algorithm.XOROSHIRO.newInstance(0L));
         long chunkStart = zufall.setDecorationSeed(this.seedInBenutzung, chunkX, chunkZ);
         Map<Erz.Art, Set<BlockPos>> ergebnis = new EnumMap<>(Erz.Art.class);

         for (Erz erz : moegliche) {
            if (erz.hoehe != null) {
               zufall.setFeatureSeed(chunkStart, erz.stelle, erz.schritt);
               int versuche = erz.anzahl.sample(zufall);

               for (int i = 0; i < versuche; i++) {
                  if (erz.seltenheit == 1.0F || !(zufall.nextFloat() >= 1.0F / erz.seltenheit)) {
                     int x = zufall.nextInt(16) + chunkX;
                     int z = zufall.nextInt(16) + chunkZ;
                     int y = erz.hoehe.sample(zufall, erz.hoehenRahmen);
                     BlockPos ursprung = new BlockPos(x, y, z);
                     ResourceKey<Biome> biom = (ResourceKey<Biome>)chunk.getBiome(x, y, z).unwrapKey().orElse(null);
                     if (biom == null || !this.verzeichnis.containsKey(biom) || this.verzeichnis.get(biom).contains(erz)) {
                        List<BlockPos> bloecke = erz.zerstreut
                           ? this.zerstreut(zufall, ursprung, erz.groesse)
                           : this.ader(zufall, ursprung, erz.groesse, erz.verwerfenAnLuft);
                        if (!bloecke.isEmpty()) {
                           ergebnis.computeIfAbsent(erz.art, a -> new HashSet<>()).addAll(bloecke);
                        }
                     }
                  }
               }
            }
         }

         this.proChunk.put(schluessel, ergebnis);
      }
   }

   private List<BlockPos> ader(WorldgenRandom zufall, BlockPos pos, int groesse, float anLuft) {
      float f = zufall.nextFloat() * (float) Math.PI;
      float g = groesse / 8.0F;
      int i = Mth.ceil((groesse / 16.0F * 2.0F + 1.0F) / 2.0F);
      double d = pos.getX() + Math.sin(f) * g;
      double e = pos.getX() - Math.sin(f) * g;
      double h = pos.getZ() + Math.cos(f) * g;
      double j = pos.getZ() - Math.cos(f) * g;
      double l = pos.getY() + zufall.nextInt(3) - 2;
      double m = pos.getY() + zufall.nextInt(3) - 2;
      int n = pos.getX() - Mth.ceil(g) - i;
      int o = pos.getY() - 2 - i;
      int p = pos.getZ() - Mth.ceil(g) - i;
      int q = 2 * (Mth.ceil(g) + i);
      int r = 2 * (2 + i);

      for (int s = n; s <= n + q; s++) {
         for (int t = p; t <= p + q; t++) {
            if (o <= this.level().getHeight(Types.MOTION_BLOCKING, s, t)) {
               return this.aderTeil(zufall, groesse, d, e, h, j, l, m, n, o, p, q, r, anLuft);
            }
         }
      }

      return List.of();
   }

   private List<BlockPos> aderTeil(
      WorldgenRandom zufall,
      int groesse,
      double startX,
      double endX,
      double startZ,
      double endZ,
      double startY,
      double endY,
      int x,
      int y,
      int z,
      int size,
      int i,
      float anLuft
   ) {
      BitSet belegt = new BitSet(size * i * size);
      MutableBlockPos wander = new MutableBlockPos();
      double[] ds = new double[groesse * 4];
      List<BlockPos> treffer = new ArrayList<>();

      for (int n = 0; n < groesse; n++) {
         float f = (float)n / groesse;
         double p = Mth.lerp(f, startX, endX);
         double q = Mth.lerp(f, startY, endY);
         double r = Mth.lerp(f, startZ, endZ);
         double s = zufall.nextDouble() * groesse / 16.0;
         double m = ((Mth.sin((float) Math.PI * f) + 1.0F) * s + 1.0) / 2.0;
         ds[n * 4] = p;
         ds[n * 4 + 1] = q;
         ds[n * 4 + 2] = r;
         ds[n * 4 + 3] = m;
      }

      for (int var58 = 0; var58 < groesse - 1; var58++) {
         if (!(ds[var58 * 4 + 3] <= 0.0)) {
            for (int o = var58 + 1; o < groesse; o++) {
               if (!(ds[o * 4 + 3] <= 0.0)) {
                  double p = ds[var58 * 4] - ds[o * 4];
                  double q = ds[var58 * 4 + 1] - ds[o * 4 + 1];
                  double r = ds[var58 * 4 + 2] - ds[o * 4 + 2];
                  double s = ds[var58 * 4 + 3] - ds[o * 4 + 3];
                  if (s * s > p * p + q * q + r * r) {
                     if (s > 0.0) {
                        ds[o * 4 + 3] = -1.0;
                     } else {
                        ds[var58 * 4 + 3] = -1.0;
                     }
                  }
               }
            }
         }
      }

      for (int var59 = 0; var59 < groesse; var59++) {
         double u = ds[var59 * 4 + 3];
         if (!(u < 0.0)) {
            double v = ds[var59 * 4];
            double w = ds[var59 * 4 + 1];
            double aa = ds[var59 * 4 + 2];
            int ab = Math.max(Mth.floor(v - u), x);
            int ac = Math.max(Mth.floor(w - u), y);
            int ad = Math.max(Mth.floor(aa - u), z);
            int ae = Math.max(Mth.floor(v + u), ab);
            int af = Math.max(Mth.floor(w + u), ac);
            int ag = Math.max(Mth.floor(aa + u), ad);

            for (int ah = ab; ah <= ae; ah++) {
               double ai = (ah + 0.5 - v) / u;
               if (!(ai * ai >= 1.0)) {
                  for (int aj = ac; aj <= af; aj++) {
                     double ak = (aj + 0.5 - w) / u;
                     if (!(ai * ai + ak * ak >= 1.0)) {
                        for (int al = ad; al <= ag; al++) {
                           double am = (al + 0.5 - aa) / u;
                           if (!(ai * ai + ak * ak + am * am >= 1.0)) {
                              int an = ah - x + (aj - y) * size + (al - z) * size * i;
                              if (!belegt.get(an)) {
                                 belegt.set(an);
                                 wander.set(ah, aj, al);
                                 if (aj >= this.level().getMinY()
                                    && aj < this.level().getMaxY()
                                    && (this.luftpruefung.is("Aus") || this.level().getBlockState(wander).canOcclude())
                                    && this.setzen(wander, anLuft, zufall)) {
                                    treffer.add(new BlockPos(ah, aj, al));
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return treffer;
   }

   private boolean setzen(BlockPos pos, float anLuft, WorldgenRandom zufall) {
      if (anLuft != 0.0F && (anLuft == 1.0F || !(zufall.nextFloat() >= anLuft))) {
         for (Direction seite : Direction.values()) {
            if (!this.level().getBlockState(pos.relative(seite)).canOcclude() && anLuft != 1.0F) {
               return false;
            }
         }

         return true;
      } else {
         return true;
      }
   }

   private List<BlockPos> zerstreut(WorldgenRandom zufall, BlockPos pos, int groesse) {
      List<BlockPos> treffer = new ArrayList<>();
      int i = zufall.nextInt(groesse + 1);

      for (int j = 0; j < i; j++) {
         int weite = Math.min(j, 7);
         int x = streuung(zufall, weite) + pos.getX();
         int y = streuung(zufall, weite) + pos.getY();
         int z = streuung(zufall, weite) + pos.getZ();
         BlockPos stelle = new BlockPos(x, y, z);
         if ((this.luftpruefung.is("Aus") || this.level().getBlockState(stelle).canOcclude()) && this.setzen(stelle, 1.0F, zufall)) {
            treffer.add(stelle);
         }
      }

      return treffer;
   }

   private static int streuung(WorldgenRandom zufall, int weite) {
      return Math.round((zufall.nextFloat() - zufall.nextFloat()) * weite);
   }

   @Override
   public void onWorldRender(WeltRender render) {
      if (!this.proChunk.isEmpty()) {
         int gezeichnet = 0;
         int grenze = this.hoechstens.getInt();

         for (Map<Erz.Art, Set<BlockPos>> chunk : this.proChunk.values()) {
            for (Entry<Erz.Art, Set<BlockPos>> eintrag : chunk.entrySet()) {
               BooleanSetting an = this.arten.get(eintrag.getKey());
               if (an != null && an.get()) {
                  int farbe = eintrag.getKey().farbe();

                  for (BlockPos pos : eintrag.getValue()) {
                     if (gezeichnet >= grenze) {
                        return;
                     }

                     render.box(new AABB(pos), farbe, false);
                     gezeichnet++;
                  }
               }
            }
         }
      }
   }

   @Override
   public String hudSuffix() {
      if (this.seedInBenutzung == null) {
         return "kein Seed";
      } else {
         int summe = 0;

         for (Map<Erz.Art, Set<BlockPos>> chunk : this.proChunk.values()) {
            for (Set<BlockPos> stellen : chunk.values()) {
               summe += stellen.size();
            }
         }

         return String.valueOf(summe);
      }
   }

   public void seedGewechselt() {
      if (this.isEnabled()) {
         this.neuAufbauen();
      }
   }
}
