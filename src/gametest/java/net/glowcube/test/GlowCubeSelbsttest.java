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
            System.out.println("[Selbsttest] FEHLER (" + fehler.size() + "):");
            fehler.forEach(f -> System.out.println("[Selbsttest]   " + f));
        }
    }
}
