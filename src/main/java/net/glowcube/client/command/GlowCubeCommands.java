package net.glowcube.client.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Locale;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.agent.AgentSteuerung;
import net.glowcube.client.core.Module;
import net.glowcube.client.gui.Layout;
import net.glowcube.client.integration.SeedBridge;
import net.glowcube.client.module.karte.Wegpunkte;
import net.glowcube.client.module.misc.Panic;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.CopyToClipboard;
import net.minecraft.network.chat.ClickEvent.SuggestCommand;
import net.minecraft.network.chat.HoverEvent.ShowText;

public final class GlowCubeCommands {
   private GlowCubeCommands() {
   }

   public static void registrieren() {
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(zweig, zugriff) -> {
               zweig.register(
                  (LiteralArgumentBuilder)ClientCommands.literal("coordinates")
                     .executes(kontext -> koordinaten((FabricClientCommandSource)kontext.getSource()))
               );
               zweig.register(
                  (LiteralArgumentBuilder)ClientCommands.literal("koordinaten")
                     .executes(kontext -> koordinaten((FabricClientCommandSource)kontext.getSource()))
               );
               zweig.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommands.literal("agentort").executes(kontext -> {
                        BlockPos p = ((FabricClientCommandSource)kontext.getSource()).getPlayer().blockPosition();
                        sagen((FabricClientCommandSource)kontext.getSource(), AgentSteuerung.ortSetzen(p.getX(), p.getY(), p.getZ()));
                        return 1;
                     })).then(ClientCommands.literal("weg").executes(kontext -> {
                        sagen((FabricClientCommandSource)kontext.getSource(), AgentSteuerung.ortLoeschen());
                        return 1;
                     })))
                     .then(
                        ClientCommands.argument("x", IntegerArgumentType.integer())
                           .then(
                              ClientCommands.argument("y", IntegerArgumentType.integer())
                                 .then(
                                    ClientCommands.argument("z", IntegerArgumentType.integer())
                                       .executes(
                                          kontext -> {
                                             sagen(
                                                (FabricClientCommandSource)kontext.getSource(),
                                                AgentSteuerung.ortSetzen(
                                                   IntegerArgumentType.getInteger(kontext, "x"),
                                                   IntegerArgumentType.getInteger(kontext, "y"),
                                                   IntegerArgumentType.getInteger(kontext, "z")
                                                )
                                             );
                                             return 1;
                                          }
                                       )
                                 )
                           )
                     )
               );
               zweig.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommands.literal("agentkiste").executes(kontext -> {
                  sagen((FabricClientCommandSource)kontext.getSource(), AgentSteuerung.kisteMarkieren());
                  return 1;
               })).then(ClientCommands.literal("weg").executes(kontext -> {
                  sagen((FabricClientCommandSource)kontext.getSource(), AgentSteuerung.kisteLoeschen());
                  return 1;
               })));

               for (String wort : new String[]{"wp", "wegpunkt"}) {
                  zweig.register(
                     (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommands.literal(wort)
                                 .executes(kontext -> {
                                    sagen((FabricClientCommandSource)kontext.getSource(), Wegpunkte.auflisten());
                                    return 1;
                                 }))
                              .then(
                                 ClientCommands.literal("add")
                                    .then(
                                       ((RequiredArgumentBuilder)ClientCommands.argument("name", StringArgumentType.word())
                                             .executes(
                                                kontext -> {
                                                   BlockPos p = ((FabricClientCommandSource)kontext.getSource()).getPlayer().blockPosition();
                                                   sagen(
                                                      (FabricClientCommandSource)kontext.getSource(),
                                                      Wegpunkte.hinzufuegen(StringArgumentType.getString(kontext, "name"), p.getX(), p.getY(), p.getZ())
                                                   );
                                                   return 1;
                                                }
                                             ))
                                          .then(
                                             ClientCommands.argument("x", IntegerArgumentType.integer())
                                                .then(
                                                   ClientCommands.argument("y", IntegerArgumentType.integer())
                                                      .then(
                                                         ClientCommands.argument("z", IntegerArgumentType.integer())
                                                            .executes(
                                                               kontext -> {
                                                                  sagen(
                                                                     (FabricClientCommandSource)kontext.getSource(),
                                                                     Wegpunkte.hinzufuegen(
                                                                        StringArgumentType.getString(kontext, "name"),
                                                                        IntegerArgumentType.getInteger(kontext, "x"),
                                                                        IntegerArgumentType.getInteger(kontext, "y"),
                                                                        IntegerArgumentType.getInteger(kontext, "z")
                                                                     )
                                                                  );
                                                                  return 1;
                                                               }
                                                            )
                                                      )
                                                )
                                          )
                                    )
                              ))
                           .then(ClientCommands.literal("del").then(ClientCommands.argument("name", StringArgumentType.word()).executes(kontext -> {
                              sagen((FabricClientCommandSource)kontext.getSource(), Wegpunkte.entfernen(StringArgumentType.getString(kontext, "name")));
                              return 1;
                           }))))
                        .then(ClientCommands.literal("tp").then(ClientCommands.argument("name", StringArgumentType.word()).executes(kontext -> {
                           sagen((FabricClientCommandSource)kontext.getSource(), Wegpunkte.teleport(StringArgumentType.getString(kontext, "name")));
                           return 1;
                        })))
                  );
               }

               zweig.register((LiteralArgumentBuilder)ClientCommands.literal("panic").executes(kontext -> {
                  sagen((FabricClientCommandSource)kontext.getSource(), "Panic: " + Panic.ausfuehren() + " Features ausgeschaltet.");
                  return 1;
               }));
               zweig.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommands.literal("strike").executes(kontext -> {
                  sagen((FabricClientCommandSource)kontext.getSource(), AgentSteuerung.zielMarkieren());
                  return 1;
               })).then(zielKoordinaten()));
               zweig.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommands.literal(
                                    "glowcube"
                                 )
                                 .then(((LiteralArgumentBuilder)ClientCommands.literal("seed").executes(kontext -> {
                                    Long seed = SeedBridge.seed();
                                    sagen((FabricClientCommandSource)kontext.getSource(), seed == null ? "Kein Seed bekannt." : "Seed: " + seed);
                                    return 1;
                                 })).then(ClientCommands.argument("wert", LongArgumentType.longArg()).executes(kontext -> {
                                    long wert = LongArgumentType.getLong(kontext, "wert");
                                    SeedBridge.setzeSeed(wert);
                                    sagen((FabricClientCommandSource)kontext.getSource(), "Seed gesetzt: " + wert);
                                    return 1;
                                 }))))
                              .then(((LiteralArgumentBuilder)ClientCommands.literal("ziel").executes(kontext -> {
                                 sagen((FabricClientCommandSource)kontext.getSource(), AgentSteuerung.zielMarkieren());
                                 return 1;
                              })).then(zielKoordinaten())))
                           .then(ClientCommands.literal("fenster").executes(kontext -> {
                              Layout.zuruecksetzen();
                              GlowCubeClient.config().save();
                              sagen((FabricClientCommandSource)kontext.getSource(), "Fenster zurueckgesetzt.");
                              return 1;
                           })))
                        .then(ClientCommands.argument("modul", StringArgumentType.word()).executes(kontext -> {
                           String name = StringArgumentType.getString(kontext, "modul");
                           Module modul = GlowCubeClient.modules().get(name);
                           if (modul == null) {
                              sagen((FabricClientCommandSource)kontext.getSource(), "Kein Modul namens " + name);
                              return 0;
                           } else {
                              modul.toggle();
                              GlowCubeClient.config().save();
                              sagen((FabricClientCommandSource)kontext.getSource(), modul.name() + ": " + (modul.isEnabled() ? "an" : "aus"));
                              return 1;
                           }
                        })))
                     .executes(
                        kontext -> {
                           sagen(
                              (FabricClientCommandSource)kontext.getSource(),
                              String.format(
                                 Locale.ROOT,
                                 "GlowCube %s - %d Module, %d aktiv. Rechte Umschalttaste oeffnet das Menue.",
                                 "1.0.0",
                                 GlowCubeClient.modules().all().size(),
                                 GlowCubeClient.modules().enabled().size()
                              )
                           );
                           return 1;
                        }
                     )
               );
            }
         );
   }

   private static RequiredArgumentBuilder<FabricClientCommandSource, Integer> zielKoordinaten() {
      return (RequiredArgumentBuilder<FabricClientCommandSource, Integer>)ClientCommands.argument("x", IntegerArgumentType.integer())
         .then(
            ClientCommands.argument("y", IntegerArgumentType.integer())
               .then(
                  ClientCommands.argument("z", IntegerArgumentType.integer())
                     .executes(
                        kontext -> {
                           sagen(
                              (FabricClientCommandSource)kontext.getSource(),
                              AgentSteuerung.zielSetzen(
                                 IntegerArgumentType.getInteger(kontext, "x"),
                                 IntegerArgumentType.getInteger(kontext, "y"),
                                 IntegerArgumentType.getInteger(kontext, "z")
                              )
                           );
                           return 1;
                        }
                     )
               )
         );
   }

   private static int koordinaten(FabricClientCommandSource quelle) {
      BlockPos pos = quelle.getPlayer().blockPosition();
      String text = pos.getX() + " " + pos.getY() + " " + pos.getZ();
      MutableComponent zahlen = Component.literal("[" + text + "]")
         .withStyle(
            stil -> stil.withColor(ChatFormatting.AQUA)
               .withUnderlined(true)
               .withClickEvent(new CopyToClipboard(text))
               .withHoverEvent(new ShowText(Component.literal("Klicken zum Kopieren")))
         );
      MutableComponent strike = Component.literal("[Als Strike-Ziel]")
         .withStyle(
            stil -> stil.withColor(ChatFormatting.RED)
               .withClickEvent(new SuggestCommand("/strike " + text))
               .withHoverEvent(new ShowText(Component.literal("/strike " + text + " ins Chatfeld")))
         );
      MutableComponent einsatz = Component.literal("[Als Einsatzort]")
         .withStyle(
            stil -> stil.withColor(ChatFormatting.AQUA)
               .withClickEvent(new SuggestCommand("/agentort " + text))
               .withHoverEvent(new ShowText(Component.literal("/agentort " + text + " ins Chatfeld")))
         );
      quelle.sendFeedback(
         Component.literal("[GlowCube] Du stehst bei ")
            .append(zahlen)
            .append(Component.literal(" "))
            .append(strike)
            .append(Component.literal(" "))
            .append(einsatz)
      );
      return 1;
   }

   private static void sagen(FabricClientCommandSource quelle, String text) {
      quelle.sendFeedback(Component.literal("[GlowCube] " + text));
   }
}
