package net.glowcube.client.render;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.CollectSubmits;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.ModuleManager;
import net.glowcube.client.hud.HudRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos.TemporaryCollection;
import net.minecraft.resources.Identifier;

public final class RenderBruecke {
   private RenderBruecke() {
   }

   public static void registriere(ModuleManager modules, HudRenderer hud) {
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("glowcube", "hud"), hud::render);
      LevelRenderEvents.COLLECT_SUBMITS.register((CollectSubmits)kontext -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.levelRenderer != null && mc.player != null) {
            TemporaryCollection sammlung = mc.levelRenderer.collectPerFrameRenderThreadGizmos();

            try {
               modules.onWorldRender(new WeltRender26());
            } catch (Throwable var7) {
               if (sammlung != null) {
                  try {
                     sammlung.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (sammlung != null) {
               sammlung.close();
            }
         }
      });
      GlowCubeClient.LOGGER.info("GlowCube: HUD und Welt-ESP auf Minecraft 26.4 angebunden.");
   }
}
