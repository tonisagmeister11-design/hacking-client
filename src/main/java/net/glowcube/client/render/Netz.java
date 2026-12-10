package net.glowcube.client.render;

import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Locale;
import net.glowcube.client.GlowCubeClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public final class Netz {
   private static Field schwungFeld;
   public static final int TASTE_UNBEKANNT = -1;
   public static final int TASTE_ESC = 256;
   public static final int TASTE_ENTER = 257;
   public static final int TASTE_RUECK = 259;
   public static final int TASTE_POS1 = 268;
   public static final int TASTE_NUM_ENTER = 335;
   private static Field extractorFeld;
   private static Field screenFeld;
   private static Field guiFeld;
   private static Method guiScreen;
   private static boolean gesucht;

   public static boolean holtAus(LivingEntity wesen) {
      try {
         if (schwungFeld == null) {
            schwungFeld = LivingEntity.class.getDeclaredField("swingState");
            schwungFeld.setAccessible(true);
         }

         Object zustand = schwungFeld.get(wesen);
         if (zustand == null) {
            return false;
         } else {
            for (Field f : zustand.getClass().getDeclaredFields()) {
               if (!Modifier.isStatic(f.getModifiers())) {
                  f.setAccessible(true);
                  String name = f.getName().toLowerCase(Locale.ROOT);
                  if (f.getType() == boolean.class && name.contains("swing")) {
                     if (f.getBoolean(zustand)) {
                        return true;
                     }
                  } else if (f.getType() == int.class && (name.contains("time") || name.contains("tick")) && f.getInt(zustand) > 0) {
                     return true;
                  }
               }
            }

            return false;
         }
      } catch (RuntimeException | ReflectiveOperationException var7) {
         return false;
      }
   }

   private Netz() {
   }

   public static void schwungSenden(InteractionHand hand) {
   }

   public static boolean istSchwungPaket(Packet<?> paket) {
      return paket.getClass().getSimpleName().contains("Swing");
   }

   public static void schwingen(InteractionHand hand) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         SwingAnimation art = (SwingAnimation)mc.player.getItemInHand(hand).getOrDefault(DataComponents.ATTACK_ANIMATION, SwingAnimation.DEFAULT);
         mc.player.swing(hand, art, false);
      }
   }

   public static int chunkX(ChunkPos pos) {
      return pos.x();
   }

   public static int chunkZ(ChunkPos pos) {
      return pos.z();
   }

   public static long chunkAlsLong(int x, int z) {
      return x & 4294967295L | (z & 4294967295L) << 32;
   }

   public static long chunkAlsLong(ChunkPos pos) {
      return chunkAlsLong(chunkX(pos), chunkZ(pos));
   }

   public static void chunksNeuZeichnen() {
      try {
         Minecraft mc = Minecraft.getInstance();
         if (extractorFeld == null) {
            extractorFeld = Minecraft.class.getDeclaredField("levelExtractor");
            extractorFeld.setAccessible(true);
         }

         Object extractor = extractorFeld.get(mc);
         if (extractor == null) {
            return;
         }

         Method allChanged;
         try {
            allChanged = extractor.getClass().getMethod("allChanged");
         } catch (NoSuchMethodException var4) {
            allChanged = extractor.getClass().getDeclaredMethod("allChanged");
            allChanged.setAccessible(true);
         }

         allChanged.invoke(extractor);
      } catch (ReflectiveOperationException var5) {
         GlowCubeClient.LOGGER.warn("GlowCube: Chunk-Neuzeichnen fehlgeschlagen", var5);
      }
   }

   public static int interaktZielId(ServerboundInteractPacket paket) {
      return paket.entityId();
   }

   public static Vec3 kameraPosition() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null ? mc.player.getEyePosition() : Vec3.ZERO;
   }

   public static void nachricht(Component text, boolean ueberlage) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         if (ueberlage) {
            mc.player.sendOverlayMessage(text);
         } else {
            mc.player.sendSystemMessage(text);
         }
      }
   }

   public static Screen bildschirm() {
      Minecraft mc = Minecraft.getInstance();

      try {
         if (!gesucht) {
            gesucht = true;

            try {
               screenFeld = Minecraft.class.getDeclaredField("screen");
               screenFeld.setAccessible(true);
            } catch (NoSuchFieldException var3) {
               screenFeld = null;
            }

            try {
               guiFeld = Minecraft.class.getDeclaredField("gui");
               guiFeld.setAccessible(true);
               guiScreen = guiFeld.getType().getDeclaredMethod("screen");
               guiScreen.setAccessible(true);
            } catch (NoSuchMethodException | NoSuchFieldException var2) {
               guiFeld = null;
            }
         }

         if (guiFeld != null) {
            Object gui = guiFeld.get(mc);
            if (gui != null) {
               return (Screen)guiScreen.invoke(gui);
            }
         }

         return screenFeld != null ? (Screen)screenFeld.get(mc) : null;
      } catch (ClassCastException | ReflectiveOperationException var4) {
         return null;
      }
   }

   public static void bildschirmSetzen(Screen bildschirm) {
      Minecraft.getInstance().setScreenAndShow(bildschirm);
   }

   public static boolean tasteUnten(int taste) {
      return InputConstants.isKeyDown(taste);
   }
}
