package net.glowcube.client.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.mixin.OptionInstanceAccessor;
import net.glowcube.client.render.Netz;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.server.level.ParticleStatus;

public final class Leistung {
   private static final List<Runnable> RUECKWEG = new ArrayList<>();
   private static boolean aktiv;

   private Leistung() {
   }

   public static void an(int sichtweite, boolean pixel) {
      if (!aktiv) {
         aktiv = true;
         RUECKWEG.clear();
         Minecraft mc = Minecraft.getInstance();
         Options o = mc.options;
         roh(o.graphicsPreset(), GraphicsPreset.FAST);
         setze(o.renderDistance(), sichtweite);
         setze(o.simulationDistance(), 5);
         setze(o.entityDistanceScaling(), 0.5);
         setze(o.prioritizeChunkUpdates(), PrioritizeChunkUpdates.NONE);
         setze(o.chunkSectionFadeInTime(), 0.0);
         setze(o.framerateLimit(), 260);
         setze(o.enableVsync(), false);
         setze(o.cloudStatus(), CloudStatus.OFF);
         setze(o.cloudRange(), 2);
         setze(o.weatherRadius(), 3);
         setze(o.cutoutLeaves(), false);
         setze(o.improvedTransparency(), false);
         setze(o.ambientOcclusion(), false);
         setze(o.entityShadows(), false);
         setze(o.biomeBlendRadius(), 0);
         setze(o.mipmapLevels(), 0);
         setze(o.textureFiltering(), TextureFilteringMethod.values()[0]);
         setze(o.particles(), ParticleStatus.MINIMAL);
         setze(o.hideLightningFlash(), true);
         setze(o.vignette(), false);
         setze(o.bobView(), false);
         setze(o.screenEffectScale(), 0.0);
         setze(o.fovEffectScale(), 0.0);
         setze(o.darknessEffectScale(), 0.0);
         setze(o.damageTiltStrength(), 0.0);
         setze(o.glintSpeed(), 0.0);
         setze(o.glintStrength(), 0.0);
         setze(o.menuBackgroundBlurriness(), 0);
         neuZeichnen();
         if (pixel) {
            PixelPaket.an();
         }

         GlowCubeClient.LOGGER.info("GlowCube: Ultra-Performance an ({} Werte geaendert)", RUECKWEG.size());
      }
   }

   public static void aus() {
      if (aktiv) {
         aktiv = false;
         PixelPaket.aus();

         for (int i = RUECKWEG.size() - 1; i >= 0; i--) {
            try {
               RUECKWEG.get(i).run();
            } catch (RuntimeException var3) {
               GlowCubeClient.LOGGER.warn("GlowCube: Wert nicht zurueckgesetzt", var3);
            }
         }

         RUECKWEG.clear();

         try {
            Minecraft.getInstance().options.save();
         } catch (RuntimeException var2) {
         }

         neuZeichnen();
      }
   }

   public static boolean istAktiv() {
      return aktiv;
   }

   private static <T> void setze(OptionInstance<T> option, T ziel) {
      try {
         T alt = (T)option.get();
         if (Objects.equals(alt, ziel)) {
            return;
         }

         option.set(ziel);
         if (!Objects.equals(option.get(), alt)) {
            RUECKWEG.add(() -> option.set(alt));
         }
      } catch (RuntimeException var3) {
         GlowCubeClient.LOGGER.warn("GlowCube: Option nicht gesetzt", var3);
      }
   }

   private static <T> void roh(OptionInstance<T> option, T ziel) {
      try {
         T alt = (T)option.get();
         if (Objects.equals(alt, ziel)) {
            return;
         }

         OptionInstanceAccessor<T> zugriff = (OptionInstanceAccessor<T>)(Object)option;
         zugriff.glowcube$setValue(ziel);
         RUECKWEG.add(() -> zugriff.glowcube$setValue(alt));
      } catch (RuntimeException var4) {
         GlowCubeClient.LOGGER.warn("GlowCube: Option nicht roh gesetzt", var4);
      }
   }

   private static void neuZeichnen() {
      try {
         Netz.chunksNeuZeichnen();
      } catch (RuntimeException var1) {
      }
   }
}
