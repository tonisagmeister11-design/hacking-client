package net.glowcube.client;

import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.Load;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.Unload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.loader.api.FabricLoader;
import net.glowcube.client.agent.AgentStatus;
import net.glowcube.client.agent.AgentSteuerung;
import net.glowcube.client.agent.PvpFreigabe;
import net.glowcube.client.command.GlowCubeCommands;
import net.glowcube.client.core.ConfigManager;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.ModuleManager;
import net.glowcube.client.hud.HudRenderer;
import net.glowcube.client.module.render.Search;
import net.glowcube.client.render.Netz;
import net.glowcube.client.render.RenderBruecke;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GlowCubeClient implements ClientModInitializer {
   public static final String MOD_ID = "glowcube";
   public static final String NAME = "GlowCube";
   public static final String VERSION = "1.1.0";
   public static final Logger LOGGER = LoggerFactory.getLogger("GlowCube");
   private static String target;
   private static Boolean seedCrackerFassung;
   private static ModuleManager modules;
   private static ConfigManager config;
   private final HudRenderer hud = new HudRenderer();
   private final Set<Integer> held = new HashSet<>();

   public void onInitializeClient() {
      modules = new ModuleManager();
      config = new ConfigManager(modules);
      config.load();
      modules.armLoaded();
      net.glowcube.client.extras.Weihnachten.registrieren();
      net.glowcube.client.matrix.MatrixClient.registrieren();
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> this.onTick());
      RenderBruecke.registriere(modules, this.hud);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         PvpFreigabe.zuruecksetzen();
         AgentStatus.leeren();
         modules.onWorldLeave();
         net.glowcube.client.matrix.MatrixClient.zuruecksetzen();
      });
      ClientChunkEvents.CHUNK_LOAD.register((Load)(welt, chunk) -> Search.chunkGeladen(chunk.getPos()));
      ClientChunkEvents.CHUNK_UNLOAD.register((Unload)(welt, chunk) -> Search.chunkEntladen(chunk.getPos()));
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> {
         config.save();
         // Falls Punchy abgeschaltet wurde: Datei erst nach dem Beenden umbenennen (Windows sperrt sie).
         net.glowcube.client.extras.PunchyVerwaltung.beimBeendenVorbereiten(false);
      });
      GlowCubeCommands.registrieren();
      AgentSteuerung.registrieren();
      LOGGER.info("{} {} geladen - {} Module", new Object[]{"GlowCube", VERSION, modules.all().size()});
   }

   private void onTick() {
      net.glowcube.client.module.extras.ChristmasPack.abgleichen();
      net.glowcube.client.module.extras.Punchy.abgleichen();
      this.pollKeys();
      modules.onTick();
   }

   private void pollKeys() {
      Set<Integer> bound = new HashSet<>();

      for (Module module : modules.all()) {
         if (module.hasKey()) {
            bound.add(module.key());
         }
      }

      for (int key : bound) {
         boolean down = Netz.tasteUnten(key);
         if (!down) {
            this.held.remove(key);
         } else if (this.held.add(key) && Netz.bildschirm() == null) {
            modules.onKey(key);
            config.save();
         }
      }
   }

   public static String target() {
      if (target == null) {
         target = "Fabric "
            + FabricLoader.getInstance().getModContainer("minecraft").map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("?");
      }

      return target;
   }

   public static boolean seedCrackerFassung() {
      if (seedCrackerFassung == null) {
         String fassung = FabricLoader.getInstance()
            .getModContainer("minecraft")
            .map(container -> container.getMetadata().getVersion().getFriendlyString())
            .orElse("");
         seedCrackerFassung = fassung.startsWith("1.");
      }

      return seedCrackerFassung;
   }

   public static ModuleManager modules() {
      return modules;
   }

   public static ConfigManager config() {
      return config;
   }
}
