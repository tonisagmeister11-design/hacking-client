package net.glowcube.client.module.world;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;

public final class AntiChunkBan extends Module {
   private static AntiChunkBan instanz;

   public AntiChunkBan() {
      super("AntiChunkBan", "Nimmt auch uebergrosse Chunk- und Buchpakete an", Category.EXPLOIT);
      instanz = this;
   }

   public static boolean aktiv() {
      return instanz != null && instanz.isEnabled();
   }
}
