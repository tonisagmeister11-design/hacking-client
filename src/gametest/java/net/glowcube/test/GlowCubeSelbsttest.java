package net.glowcube.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.ModuleManager;
import net.minecraft.world.level.GameType;

/** Schaltet in einer Testwelt jedes Modul kurz an und wieder aus und sammelt alle Fehler. */
public class GlowCubeSelbsttest implements FabricClientGameTest {
    private static final Set<String> AUSLASSEN = Set.of("Panic", "Christmas Pack", "Punchy");

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.takeScreenshot("00-titel");
        try (TestSingleplayerContext welt = ctx.worldBuilder()
                .adjustSettings(s -> s.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.CREATIVE))
                .create()) {
            welt.getConnection().waitForChunksRender();
            ctx.takeScreenshot("01-welt");
            List<String> fehler = new ArrayList<>();
            List<Module> alle = ctx.computeOnClient(mc -> new ArrayList<>(GlowCubeClient.modules().all()));
            System.out.println("[Selbsttest] Module: " + alle.size());
            for (Module m : alle) {
                if (AUSLASSEN.contains(m.name())) continue;
                int vorher = ModuleManager.FEHLER.size();
                try {
                    ctx.runOnClient(mc -> m.setEnabled(true));
                    ctx.waitTicks(15);
                    ctx.runOnClient(mc -> m.setEnabled(false));
                    ctx.runOnClient(mc -> { if (net.glowcube.client.render.Netz.bildschirm() != null) net.glowcube.client.render.Netz.bildschirmSetzen(null); });
                    ctx.waitTicks(3);
                } catch (Throwable t) {
                    fehler.add(m.name() + ": " + t);
                    t.printStackTrace();
                }
                if (ModuleManager.FEHLER.size() > vorher) {
                    fehler.add(m.name() + ": " + ModuleManager.FEHLER.subList(vorher, ModuleManager.FEHLER.size()));
                }
                System.out.println("[Selbsttest] ok " + m.category() + "/" + m.name());
            }
            ctx.runOnClient(mc -> net.glowcube.client.render.Netz.bildschirmSetzen(new net.glowcube.client.gui.ClickGuiScreen()));
            ctx.waitTicks(10);
            ctx.takeScreenshot("02-clickgui-bereiche");
            for (net.glowcube.client.core.Category.Bereich b : net.glowcube.client.core.Category.Bereich.values()) {
                ctx.runOnClient(mc -> {
                    net.glowcube.client.gui.ClickGuiScreen g = new net.glowcube.client.gui.ClickGuiScreen();
                    try {
                        java.lang.reflect.Field f = g.getClass().getDeclaredField("bereich");
                        f.setAccessible(true);
                        f.set(g, b);
                    } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
                    net.glowcube.client.render.Netz.bildschirmSetzen(g);
                });
                ctx.waitTicks(10);
                ctx.takeScreenshot("03-clickgui-" + b.name());
            }
            ctx.runOnClient(mc -> net.glowcube.client.render.Netz.bildschirmSetzen(null));

            // --- Christmas Pack ---
            Module weih = ctx.computeOnClient(mc -> GlowCubeClient.modules().get("Christmas Pack"));
            System.out.println("[Selbsttest] Pakete verfuegbar: " + ctx.computeOnClient(mc -> mc.getResourcePackRepository().getAvailableIds()));
            ctx.runOnClient(mc -> weih.setEnabled(true));
            ctx.waitTicks(5);
            ctx.waitFor(mc -> mc.gui.overlay() == null, 20 * 120);
            ctx.waitTicks(20);
            System.out.println("[Selbsttest] Pakete aktiv: " + ctx.computeOnClient(mc -> mc.getResourcePackRepository().getSelectedIds()) + " options=" + ctx.computeOnClient(mc -> mc.options.resourcePacks));
            ctx.runOnClient(mc -> mc.player.connection.sendCommand("time set midnight"));
            ctx.waitTicks(20);
            ctx.takeScreenshot("04-weihnachten-an");
            ctx.runOnClient(mc -> net.glowcube.client.render.Netz.bildschirmSetzen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), true)));
            ctx.waitTicks(10);
            ctx.takeScreenshot("05-weihnachten-inventar");
            ctx.runOnClient(mc -> net.glowcube.client.render.Netz.bildschirmSetzen(null));
            ctx.runOnClient(mc -> weih.setEnabled(false));
            ctx.waitTicks(5);
            ctx.waitFor(mc -> mc.gui.overlay() == null, 20 * 120);
            ctx.waitTicks(10);
            System.out.println("[Selbsttest] Pakete nach Aus: " + ctx.computeOnClient(mc -> mc.getResourcePackRepository().getSelectedIds()) + " schalter=" + weih.isEnabled());
            ctx.takeScreenshot("06-weihnachten-aus");

            // --- Punchy ---
            boolean punchyGeladen = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("punchy");
            System.out.println("[Selbsttest] Punchy geladen: " + punchyGeladen);
            if (!punchyGeladen) {
                Module punchy = ctx.computeOnClient(mc -> GlowCubeClient.modules().get("Punchy"));
                ctx.runOnClient(mc -> punchy.setEnabled(true));
                ctx.waitFor(mc -> net.glowcube.client.render.Netz.bildschirm() instanceof net.glowcube.client.extras.PunchyScreen, 100);
                ctx.waitFor(mc -> net.glowcube.client.extras.PunchyVerwaltung.neustartNoetig(), 20 * 120);
                ctx.waitTicks(10);
                ctx.takeScreenshot("07-punchy-geladen");
                ctx.runOnClient(mc -> net.glowcube.client.render.Netz.bildschirmSetzen(null));
                System.out.println("[Selbsttest] Punchy Schalter=" + punchy.isEnabled() + " neustart=" + net.glowcube.client.extras.PunchyVerwaltung.neustartNoetig());
            } else {
                ctx.takeScreenshot("08-mit-punchy");
            }
            // --- Matrix-Hack (eigene Welt, Cheats an) ---
            matrixTest(ctx, welt, fehler);
            System.out.println("[Selbsttest] FEHLER (" + fehler.size() + "):");
            fehler.forEach(f -> System.out.println("[Selbsttest]   " + f));
        }
    }

    private static int oben(net.minecraft.server.level.ServerLevel l, int x, int z) {
        return l.getChunk(x >> 4, z >> 4).getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
    }

    private static int nichtLuft(net.minecraft.server.level.ServerLevel l, int x0, int y0, int z0, int x1, int y1, int z1) {
        int n = 0;
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++)
            if (!l.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).isAir()) n++;
        return n;
    }

    private static void matrixTest(ClientGameTestContext ctx, TestSingleplayerContext welt, List<String> fehler) {
        var server = welt.getServer();
        int[] p = ctx.computeOnClient(mc -> new int[]{mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()});
        int bx = p[0] + 14, bz = p[2];
        int boden = server.computeOnServer(s -> oben(s.overworld(), bx, bz));
        // Ein Berg zum Abtragen und ein Zombie als Ziel
        server.runCommand("fill " + (bx - 4) + " " + (boden + 1) + " " + (bz - 4) + " " + (bx + 4) + " " + (boden + 14) + " " + (bz + 4) + " minecraft:stone");
        server.runCommand("fill " + (bx - 2) + " " + (boden + 15) + " " + (bz - 2) + " " + (bx + 2) + " " + (boden + 18) + " " + (bz + 2) + " minecraft:stone");
        int zx = p[0] - 10, zz = p[2] + 3;
        int zb = server.computeOnServer(s -> oben(s.overworld(), zx, zz));
        server.runCommand("summon minecraft:zombie " + zx + " " + (zb + 1) + " " + zz + " {NoAI:1b,PersistenceRequired:1b,Tags:[\"matrixziel\"]}");
        ctx.waitTicks(5);
        int bergVorher = server.computeOnServer(s -> nichtLuft(s.overworld(), bx - 4, boden + 1, bz - 4, bx + 4, boden + 18, bz + 4));
        System.out.println("[Selbsttest] Matrix: Berg-Bloecke vorher " + bergVorher);

        Module matrix = ctx.computeOnClient(mc -> GlowCubeClient.modules().get("Matrix-Hack"));
        ctx.runOnClient(mc -> matrix.setEnabled(true));
        ctx.waitFor(mc -> net.glowcube.client.matrix.MatrixClient.status() == net.glowcube.client.matrix.MatrixClient.Status.ERLAUBT, 100);
        server.waitFor(s -> s.tickRateManager().isFrozen(), 100);
        boolean unverwundbar = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getAbilities().invulnerable);
        System.out.println("[Selbsttest] Matrix: erlaubt, eingefroren=" + server.computeOnServer(s -> s.tickRateManager().isFrozen()) + " unverwundbar=" + unverwundbar);
        ctx.runOnClient(mc -> ((net.glowcube.client.matrix.MatrixScreen)net.glowcube.client.render.Netz.bildschirm()).testZentrieren("minecraft:overworld", p[0], p[2], 3.0F));
        ctx.waitTicks(80);
        ctx.takeScreenshot("10-matrix-karte");

        net.glowcube.client.matrix.MatrixScreen[] scr = new net.glowcube.client.matrix.MatrixScreen[1];
        ctx.runOnClient(mc -> scr[0] = (net.glowcube.client.matrix.MatrixScreen)net.glowcube.client.render.Netz.bildschirm());

        // Schwert auf den Zombie
        float lebenVorher = server.computeOnServer(s -> zombie(s).getHealth());
        ctx.runOnClient(mc -> scr[0].testAusloesen(0, zx + 0.5, zz + 0.5, null, 6, 6.0F));
        ctx.waitTicks(1);
        ctx.takeScreenshot("11-matrix-schwert");
        ctx.waitTicks(4);
        float lebenNachher = server.computeOnServer(s -> zombie(s).getHealth());
        System.out.println("[Selbsttest] Matrix: Zombie-Leben " + lebenVorher + " -> " + lebenNachher);
        if (!(lebenNachher < lebenVorher)) fehler.add("Matrix: Schwert hat den Zombie nicht getroffen");
        // Schwert-Display muss nach kurzer Zeit wieder weg sein
        ctx.waitTicks(10);
        long displays = server.computeOnServer(s -> java.util.stream.StreamSupport.stream(s.overworld().getAllEntities().spliterator(), false)
            .filter(e -> e instanceof net.minecraft.world.entity.Display.ItemDisplay).count());
        System.out.println("[Selbsttest] Matrix: Schwert-Displays uebrig " + displays);
        if (displays != 0) fehler.add("Matrix: Schwert-Display nicht entfernt");
        // Shift-Kill (Staerke 0)
        ctx.runOnClient(mc -> scr[0].testAusloesen(0, zx + 0.5, zz + 0.5, null, 6, 0.0F));
        ctx.waitTicks(5);
        boolean tot = server.computeOnServer(s -> zombie(s) == null || !zombie(s).isAlive());
        System.out.println("[Selbsttest] Matrix: Zombie tot " + tot);
        if (!tot) fehler.add("Matrix: Toeten hat nicht funktioniert");

        // Berg abtragen
        ctx.runOnClient(mc -> scr[0].testAusloesen(3, bx + 0.5, bz + 0.5, null, 6, 6.0F));
        ctx.waitTicks(20);
        int bergNachher = server.computeOnServer(s -> nichtLuft(s.overworld(), bx - 4, boden + 1, bz - 4, bx + 4, boden + 18, bz + 4));
        System.out.println("[Selbsttest] Matrix: Berg-Bloecke nachher " + bergNachher);
        if (bergNachher > bergVorher / 10) fehler.add("Matrix: Abtragen hat den Berg nicht entfernt (" + bergNachher + ")");
        ctx.waitTicks(60);
        ctx.takeScreenshot("12-matrix-abgetragen");

        // Bloecke setzen
        int gx = p[0], gz = p[2] - 12;
        int gb = server.computeOnServer(s -> oben(s.overworld(), gx, gz));
        ctx.runOnClient(mc -> { try { var f = scr[0].getClass().getDeclaredField("block"); f.setAccessible(true); f.set(scr[0], "minecraft:gold_block"); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } });
        ctx.runOnClient(mc -> scr[0].testAusloesen(1, gx + 0.5, gz + 0.5, null, 3, 6.0F));
        ctx.waitTicks(10);
        String gesetzt = server.computeOnServer(s -> s.overworld().getBlockState(new net.minecraft.core.BlockPos(gx, gb + 1, gz)).getBlock().toString());
        System.out.println("[Selbsttest] Matrix: gesetzt " + gesetzt);
        if (!gesetzt.contains("gold_block")) fehler.add("Matrix: Block setzen fehlgeschlagen (" + gesetzt + ")");

        // Anheben, TNT, Blitz
        int fallendVorher = server.computeOnServer(s -> zaehle(s, net.minecraft.world.entity.item.FallingBlockEntity.class));
        ctx.runOnClient(mc -> scr[0].testAusloesen(4, p[0] + 0.5, p[2] + 14.5, null, 3, 6.0F));
        ctx.waitTicks(3);
        int fallend = server.computeOnServer(s -> zaehle(s, net.minecraft.world.entity.item.FallingBlockEntity.class)) - fallendVorher;
        System.out.println("[Selbsttest] Matrix: angehobene Bloecke " + fallend);
        if (fallend <= 0) fehler.add("Matrix: Anheben hat nichts angehoben");
        int tx = p[0] - 14, tz = p[2] - 14;
        int tb = server.computeOnServer(s -> oben(s.overworld(), tx, tz));
        ctx.runOnClient(mc -> scr[0].testAusloesen(2, tx + 0.5, tz + 0.5, null, 3, 6.0F));
        ctx.waitTicks(5);
        int tbNach = server.computeOnServer(s -> oben(s.overworld(), tx, tz));
        System.out.println("[Selbsttest] Matrix: TNT Oberflaeche " + tb + " -> " + tbNach);
        if (!(tbNach < tb)) fehler.add("Matrix: TNT hat keinen Krater gemacht");
        ctx.runOnClient(mc -> scr[0].testAusloesen(5, p[0] + 8.5, p[2] - 8.5, null, 3, 6.0F));
        ctx.waitTicks(80);
        ctx.takeScreenshot("13-matrix-nach-aktionen");

        // Einfrieren umschalten und Schliessen
        ctx.runOnClient(mc -> net.glowcube.client.matrix.MatrixClient.senden(new net.glowcube.client.matrix.MatrixProtokoll.Schreiber(net.glowcube.client.matrix.MatrixProtokoll.C_EINFRIEREN).bool(false).fertig()));
        server.waitFor(s -> !s.tickRateManager().isFrozen(), 40);
        ctx.runOnClient(mc -> net.glowcube.client.matrix.MatrixClient.senden(new net.glowcube.client.matrix.MatrixProtokoll.Schreiber(net.glowcube.client.matrix.MatrixProtokoll.C_EINFRIEREN).bool(true).fertig()));
        server.waitFor(s -> s.tickRateManager().isFrozen(), 40);
        ctx.runOnClient(mc -> matrix.setEnabled(false));
        server.waitFor(s -> !s.tickRateManager().isFrozen(), 40);
        boolean nachher = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getAbilities().invulnerable);
        boolean kreativ = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).isCreative());
        System.out.println("[Selbsttest] Matrix: geschlossen, eingefroren=" + server.computeOnServer(s -> s.tickRateManager().isFrozen()) + " unverwundbar=" + nachher + " kreativ=" + kreativ + " schalter=" + matrix.isEnabled() + " bildschirm=" + ctx.computeOnClient(mc -> String.valueOf(net.glowcube.client.render.Netz.bildschirm())));
        if (server.computeOnServer(s -> s.tickRateManager().isFrozen())) fehler.add("Matrix: Welt nach dem Schliessen noch eingefroren");

        // Ohne Rechte: Cheats aus -> Zugriff verweigert
        server.runOnServer(s -> {
            s.getWorldData().setAllowCommands(false);
            s.getPlayerList().getPlayers().forEach(pl -> s.getPlayerList().sendPlayerPermissionLevel(pl));
        });
        ctx.waitTicks(5);
        ctx.runOnClient(mc -> matrix.setEnabled(true));
        ctx.waitFor(mc -> net.glowcube.client.matrix.MatrixClient.status() != net.glowcube.client.matrix.MatrixClient.Status.PRUEFT, 100);
        System.out.println("[Selbsttest] Matrix ohne Rechte: " + ctx.computeOnClient(mc -> net.glowcube.client.matrix.MatrixClient.status() + " / " + net.glowcube.client.matrix.MatrixClient.grund()));
        ctx.waitTicks(5);
        ctx.takeScreenshot("14-matrix-verweigert");
        if (ctx.computeOnClient(mc -> net.glowcube.client.matrix.MatrixClient.status()) != net.glowcube.client.matrix.MatrixClient.Status.VERBOTEN) fehler.add("Matrix: ohne Rechte nicht verweigert");
        if (server.computeOnServer(s -> s.tickRateManager().isFrozen())) fehler.add("Matrix: ohne Rechte trotzdem eingefroren");
        ctx.runOnClient(mc -> matrix.setEnabled(false));
        ctx.runOnClient(mc -> { if (net.glowcube.client.render.Netz.bildschirm() != null) net.glowcube.client.render.Netz.bildschirmSetzen(null); });
    }

    private static net.minecraft.world.entity.LivingEntity zombie(net.minecraft.server.MinecraftServer s) {
        for (net.minecraft.world.entity.Entity e : s.overworld().getAllEntities())
            if (e instanceof net.minecraft.world.entity.monster.zombie.Zombie z && e.entityTags().contains("matrixziel")) return z;
        return null;
    }

    private static int zaehle(net.minecraft.server.MinecraftServer s, Class<?> typ) {
        int n = 0;
        for (net.minecraft.world.entity.Entity e : s.overworld().getAllEntities()) if (typ.isInstance(e)) n++;
        return n;
    }
}
