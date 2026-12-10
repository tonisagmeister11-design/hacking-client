package net.glowcube.client.extras;

import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.glowcube.client.GlowCubeClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

/** Das im Mod-Jar mitgelieferte Christmas Pack als normales Ressourcenpaket. */
public final class Weihnachten {
   public static final Identifier ID = Identifier.fromNamespaceAndPath("glowcube", "christmas_pack");
   private static String packId;

   private Weihnachten() {
   }

   public static void registrieren() {
      FabricLoader.getInstance().getModContainer(GlowCubeClient.MOD_ID).ifPresent(mod -> {
         boolean ok = ResourceLoader.registerBuiltinPack(ID, "resourcepacks/christmas_pack", mod,
            Component.literal("Christmas Pack (GlowCube)"), PackActivationType.NORMAL);
         if (!ok) {
            GlowCubeClient.LOGGER.warn("GlowCube: Christmas Pack konnte nicht registriert werden");
         }
      });
   }

   /** Sucht die Paket-ID, unter der Fabric das eingebaute Paket fuehrt. */
   private static String packId(PackRepository repo) {
      if (packId == null || repo.getPack(packId) == null) {
         packId = null;
         for (String id : repo.getAvailableIds()) {
            if (id.equals(ID.toString()) || id.endsWith("christmas_pack")) {
               packId = id;
               break;
            }
         }
      }
      return packId;
   }

   /** null = Paket (noch) nicht bekannt. */
   public static Boolean ausgewaehlt() {
      Minecraft mc = Minecraft.getInstance();
      PackRepository repo = mc.getResourcePackRepository();
      String id = packId(repo);
      return id == null ? null : repo.getSelectedIds().contains(id);
   }

   public static void setzen(boolean an) {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         PackRepository repo = mc.getResourcePackRepository();
         repo.reload();
         String id = packId(repo);
         if (id == null) {
            GlowCubeClient.LOGGER.warn("GlowCube: Christmas Pack nicht im Paket-Verzeichnis gefunden");
            return;
         }
         boolean geaendert = an ? repo.addPack(id) : repo.removePack(id);
         if (geaendert) {
            // Wie im Ressourcenpaket-Menue: Optionen speichern und Ressourcen neu laden.
            mc.options.updateResourcePacks(repo);
         }
      });
   }
}
