package net.glowcube.client.module.render;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BlockListSetting;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.render.Netz;
import net.glowcube.client.render.WeltRender;
import net.glowcube.client.util.ColorUtil;
import net.glowcube.client.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Search extends Module {
   private final ModeSetting darstellung = this.register(
      new ModeSetting("Darstellung", "Kasten, Linie zum Fund, oder beides", "Kasten", "Kasten", "Kasten+Linie", "Linie")
   );
   private final BooleanSetting schimmer = this.register(new BooleanSetting("Schimmer", "Zusaetzlicher blasser Rahmen um jeden Fund", true));
   private final NumberSetting hoechstens = this.register(
      new NumberSetting("Hoechstens", "Wie viele Funde gleichzeitig gezeichnet werden", 3000.0, 100.0, 20000.0, 100.0)
   );
   private final BlockListSetting bloecke = this.register(
      new BlockListSetting(
         "Bloecke",
         "Wonach gesucht wird",
         "diamond_ore",
         "deepslate_diamond_ore",
         "emerald_ore",
         "deepslate_emerald_ore",
         "ancient_debris",
         "diamond_block",
         "emerald_block"
      )
   );
   private static final Set<BlockPos> FUNDE = ConcurrentHashMap.newKeySet();
   private static final Deque<ChunkPos> WARTESCHLANGE = new ArrayDeque<>();
   private static Search instanz;
   private Set<String> letzteListe = Set.of();

   public Search() {
      super("Search", "Markiert gesuchte Bloecke, ohne die Sicht zu veraendern", Category.RENDER, 15);
      instanz = this;
   }

   @Override
   public void onEnable() {
      this.alleNeu();
   }

   @Override
   public void onDisable() {
      FUNDE.clear();
      synchronized (WARTESCHLANGE) {
         WARTESCHLANGE.clear();
      }
   }

   public void alleNeu() {
      FUNDE.clear();
      synchronized (WARTESCHLANGE) {
         WARTESCHLANGE.clear();
         if (this.inGame()) {
            int sicht = mc.options.getEffectiveRenderDistance();
            ChunkPos mitte = this.player().chunkPosition();

            for (int dx = -sicht; dx <= sicht; dx++) {
               for (int dz = -sicht; dz <= sicht; dz++) {
                  WARTESCHLANGE.add(new ChunkPos(Netz.chunkX(mitte) + dx, Netz.chunkZ(mitte) + dz));
               }
            }
         }
      }
   }

   @Override
   public void onTick() {
      Set<String> jetzt = Set.copyOf(this.bloecke.ids());
      if (!jetzt.equals(this.letzteListe)) {
         this.letzteListe = jetzt;
         this.alleNeu();
      } else {
         ChunkPos naechster;
         synchronized (WARTESCHLANGE) {
            naechster = WARTESCHLANGE.poll();
         }

         if (naechster != null) {
            this.durchsuchen(naechster);
         }
      }
   }

   private void durchsuchen(ChunkPos chunkPos) {
      if (this.inGame() && this.level().getChunkSource().hasChunk(Netz.chunkX(chunkPos), Netz.chunkZ(chunkPos))) {
         LevelChunk chunk = this.level().getChunk(Netz.chunkX(chunkPos), Netz.chunkZ(chunkPos));
         LevelChunkSection[] abschnitte = chunk.getSections();
         int basis = chunk.getMinY();

         for (int i = 0; i < abschnitte.length; i++) {
            LevelChunkSection abschnitt = abschnitte[i];
            if (abschnitt != null && !abschnitt.hasOnlyAir() && abschnitt.maybeHas(this::gesucht)) {
               int unten = basis + i * 16;

               for (int y = 0; y < 16; y++) {
                  for (int x = 0; x < 16; x++) {
                     for (int z = 0; z < 16; z++) {
                        BlockState zustand = abschnitt.getBlockState(x, y, z);
                        if (!zustand.isAir() && this.gesucht(zustand)) {
                           FUNDE.add(new BlockPos(chunkPos.getMinBlockX() + x, unten + y, chunkPos.getMinBlockZ() + z));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean gesucht(BlockState zustand) {
      return this.bloecke.contains(BuiltInRegistries.BLOCK.getKey(zustand.getBlock()).toString());
   }

   public static void blockGeaendert(BlockPos pos, BlockState zustand) {
      if (instanz != null && instanz.isEnabled()) {
         if (instanz.gesucht(zustand)) {
            FUNDE.add(pos.immutable());
         } else {
            FUNDE.remove(pos);
         }
      }
   }

   public static void chunkGeladen(ChunkPos pos) {
      if (instanz != null && instanz.isEnabled()) {
         synchronized (WARTESCHLANGE) {
            WARTESCHLANGE.add(pos);
         }
      }
   }

   public static void chunkEntladen(ChunkPos pos) {
      if (instanz != null) {
         FUNDE.removeIf(p -> p.getX() >> 4 == Netz.chunkX(pos) && p.getZ() >> 4 == Netz.chunkZ(pos));
      }
   }

   @Override
   public void onWorldRender(WeltRender render) {
      if (!FUNDE.isEmpty()) {
         Vec3 auge = Netz.kameraPosition();
         int farbe = Theme.accentStart();
         int linienFarbe = ColorUtil.fade(farbe, 0.5F);
         int gezeichnet = 0;
         int grenze = this.hoechstens.getInt();
         double weite = Math.pow(Minecraft.getInstance().options.getEffectiveRenderDistance() * 16, 2.0);

         for (BlockPos pos : FUNDE) {
            if (gezeichnet >= grenze) {
               break;
            }

            Vec3 mitte = Vec3.atCenterOf(pos);
            if (!(mitte.distanceToSqr(auge) > weite)) {
               if (!this.darstellung.is("Linie")) {
                  render.box(new AABB(pos), farbe, this.schimmer.get());
               }

               if (!this.darstellung.is("Kasten")) {
                  render.tracer(mitte, linienFarbe);
               }

               gezeichnet++;
            }
         }
      }
   }

   @Override
   public String hudSuffix() {
      return FUNDE.isEmpty() ? null : String.valueOf(FUNDE.size());
   }
}
