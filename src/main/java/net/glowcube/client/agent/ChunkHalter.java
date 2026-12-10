package net.glowcube.client.agent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.glowcube.client.GlowCubeClient;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

final class ChunkHalter {
   private final Set<Long> erzwungen = new HashSet<>();
   private ServerLevel welt;

   void halten(ServerLevel neueWelt, BlockPos um, int radius) {
      if (this.welt != null && this.welt != neueWelt) {
         this.freigeben();
      }

      this.welt = neueWelt;
      Set<Long> gewuenscht = new HashSet<>();

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dz = -radius; dz <= radius; dz++) {
            gewuenscht.add(AgentFassung.chunk(um, dx, dz));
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

   void freigeben() {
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
}
