package net.glowcube.client.agent;

import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.Module;
import net.glowcube.client.module.agent.AgentModul;
import net.glowcube.client.render.Netz;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class AgentSteuerung {
   private AgentSteuerung() {
   }

   public static void registrieren() {
      ServerTickEvents.END_SERVER_TICK.register(AgentWelt::tick);
      ServerLifecycleEvents.SERVER_STOPPING.register(AgentWelt::herunterfahren);
      OrbitalStrike.registrieren();
      AgentFassung.kanaeleRegistrieren();
      ClientPlayNetworking.registerGlobalReceiver(AgentPaket.TYP, (paket, kontext) -> vomServer(paket.text()));
   }

   private static void vomServer(String text) {
      if (text.startsWith("status;")) {
         AgentStatus.setzen(AgentStatus.lesen(text.substring("status;".length())));
      } else {
         String[] teile = text.split(";");
         if (teile.length == 2 && teile[0].equals("pvppro") && teile[1].equals("an")) {
            PvpFreigabe.vomServerErlaubt();
         } else {
            if (teile.length >= 2 && teile[0].equals("aus")) {
               int nummer = teile.length >= 3 ? zahl(teile[2]) : 0;
               Minecraft.getInstance().execute(() -> {
                  for (Module modul : GlowCubeClient.modules().all()) {
                     if (modul instanceof AgentModul agent && agent.auftrag().name().equals(teile[1])) {
                        if (nummer == 0) {
                           agent.setEnabledSilently(false);
                        } else {
                           agent.agentBeendet(nummer);
                        }
                     }
                  }
               });
            }
         }
      }
   }

   private static int zahl(String text) {
      try {
         return Integer.parseInt(text);
      } catch (NumberFormatException var2) {
         return 0;
      }
   }

   private static boolean anPlugin(String text, boolean melden) {
      if (ClientPlayNetworking.canSend(AgentPaket.TYP)) {
         ClientPlayNetworking.send(new AgentPaket(text));
         return true;
      } else {
         if (melden) {
            Netz.nachricht(Component.literal("§c[Agent] Dieser Server hat das GlowCube-Agent-Plugin nicht."), false);
         }

         return false;
      }
   }

   public static boolean starten(Auftrag auftrag, int nummer, String art, AgentWerte werte) {
      Minecraft mc = Minecraft.getInstance();
      IntegratedServer server = mc.getSingleplayerServer();
      if (mc.player == null) {
         return false;
      } else if (server == null) {
         return anPlugin("start;" + auftrag.name() + ";" + nummer + ";" + art + ";" + werte.alsText(), nummer == 1);
      } else {
         UUID spieler = mc.player.getUUID();
         server.execute(() -> AgentWelt.starten(server, spieler, auftrag, nummer, art, werte));
         return true;
      }
   }

   public static void zurueck(Auftrag auftrag, int nummer) {
      Minecraft mc = Minecraft.getInstance();
      IntegratedServer server = mc.getSingleplayerServer();
      if (mc.player != null) {
         if (server == null) {
            anPlugin("zurueck;" + auftrag.name() + ";" + nummer, false);
         } else {
            UUID spieler = mc.player.getUUID();
            server.execute(() -> AgentWelt.zurueck(server, spieler, auftrag, nummer));
         }
      }
   }

   public static void einstellen(Auftrag auftrag, int nummer, AgentWerte werte) {
      Minecraft mc = Minecraft.getInstance();
      IntegratedServer server = mc.getSingleplayerServer();
      if (mc.player != null) {
         if (server == null) {
            anPlugin("werte;" + auftrag.name() + ";" + nummer + ";" + werte.alsText(), false);
         } else {
            UUID spieler = mc.player.getUUID();
            server.execute(() -> AgentWelt.einstellen(spieler, auftrag, nummer, werte));
         }
      }
   }

   public static void alleZurueck() {
      Minecraft mc = Minecraft.getInstance();
      IntegratedServer server = mc.getSingleplayerServer();
      if (mc.player != null) {
         if (server == null) {
            anPlugin("alle", false);
         } else {
            UUID spieler = mc.player.getUUID();
            server.execute(() -> {
               for (Auftrag auftrag : Auftrag.values()) {
                  AgentWelt.zurueck(server, spieler, auftrag, 0);
               }
            });
         }
      }
   }

   public static String ortSetzen(int x, int y, int z) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return "Nicht in einer Welt.";
      } else {
         IntegratedServer server = mc.getSingleplayerServer();
         BlockPos pos = new BlockPos(x, y, z);
         if (server != null) {
            UUID spieler = mc.player.getUUID();
            server.execute(() -> {
               ServerPlayer sp = server.getPlayerList().getPlayer(spieler);
               if (sp != null) {
                  AgentWelt.ortSetzen(spieler, new AgentWelt.WeltOrt(sp.level(), pos));
               }
            });
         } else if (!anPlugin("ort;" + x + ";" + y + ";" + z, false)) {
            return "Dieser Server hat das GlowCube-Agent-Plugin nicht.";
         }

         return "Einsatzort: " + x + " " + y + " " + z + " - neue Agenten arbeiten jetzt dort (Guardian und Jaeger bleiben bei dir).";
      }
   }

   public static String ortLoeschen() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return "Nicht in einer Welt.";
      } else {
         IntegratedServer server = mc.getSingleplayerServer();
         if (server != null) {
            UUID spieler = mc.player.getUUID();
            server.execute(() -> AgentWelt.ortSetzen(spieler, null));
         } else {
            anPlugin("ort;weg", false);
         }

         return "Einsatzort geloescht - Agenten starten wieder bei dir.";
      }
   }

   public static String kisteMarkieren() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return "Nicht in einer Welt.";
      } else {
         HitResult treffer = mc.player.pick(6.0, 1.0F, false);
         if (treffer instanceof BlockHitResult block && treffer.getType() == Type.BLOCK) {
            BlockPos pos = block.getBlockPos();
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null) {
               UUID spieler = mc.player.getUUID();
               server.execute(
                  () -> {
                     ServerPlayer sp = server.getPlayerList().getPlayer(spieler);
                     if (sp != null) {
                        ServerLevel welt = sp.level();
                        if (!AgentKiste.istKiste(welt, pos)) {
                           AgentWelt.melden(sp, ChatFormatting.RED, "Das ist keine Kiste und kein Fass.");
                        } else {
                           AgentWelt.kisteSetzen(spieler, new AgentWelt.WeltOrt(welt, pos));
                           AgentWelt.melden(
                              sp,
                              ChatFormatting.GREEN,
                              "Sammelkiste gesetzt: " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " - volle Agenten bringen ihre Beute hierher."
                           );
                        }
                     }
                  }
               );
            } else if (!anPlugin("kiste;" + pos.getX() + ";" + pos.getY() + ";" + pos.getZ(), false)) {
               return "Dieser Server hat das GlowCube-Agent-Plugin nicht.";
            }

            return "Sammelkiste wird gesetzt ...";
         } else {
            return "Schau auf eine Kiste oder ein Fass (hoechstens 6 Bloecke weit).";
         }
      }
   }

   public static String kisteLoeschen() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return "Nicht in einer Welt.";
      } else {
         IntegratedServer server = mc.getSingleplayerServer();
         if (server != null) {
            UUID spieler = mc.player.getUUID();
            server.execute(() -> AgentWelt.kisteSetzen(spieler, null));
         } else {
            anPlugin("kiste;weg", false);
         }

         return "Sammelkiste geloescht - volle Agenten kommen wieder zu dir.";
      }
   }

   public static String zielMarkieren() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return "Nicht in einer Welt.";
      } else {
         HitResult treffer = mc.player.pick(500.0, 1.0F, false);
         if (treffer instanceof BlockHitResult block && treffer.getType() == Type.BLOCK) {
            BlockPos pos = block.getBlockPos();
            return zielSetzen(pos.getX(), pos.getY(), pos.getZ());
         } else {
            return "Kein Block in Sicht - schau auf die Stelle oder gib /strike x y z ein.";
         }
      }
   }

   public static String zielSetzen(int x, int y, int z) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return "Nicht in einer Welt.";
      } else {
         IntegratedServer server = mc.getSingleplayerServer();
         if (server != null) {
            UUID spieler = mc.player.getUUID();
            BlockPos pos = new BlockPos(x, y, z);
            server.execute(() -> OrbitalStrike.zielSetzen(spieler, pos));
         } else if (!anPlugin("ziel;" + x + ";" + y + ";" + z, false)) {
            return "Dieser Server hat das GlowCube-Plugin nicht - dort gibt es keinen Orbital Strike.";
         }

         return "Orbital-Strike-Ziel: " + x + " " + y + " " + z + " - jetzt den Hebel oben auf der Kanone umlegen.";
      }
   }
}
