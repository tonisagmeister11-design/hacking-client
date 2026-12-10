package net.glowcube.client.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.module.agent.AgentUebersicht;
import net.glowcube.client.module.agent.AgentZurueck;
import net.glowcube.client.module.agent.BuilderAgent;
import net.glowcube.client.module.agent.ErzAgent;
import net.glowcube.client.module.agent.FarmAgent;
import net.glowcube.client.module.agent.GuardianAgent;
import net.glowcube.client.module.agent.HolzAgent;
import net.glowcube.client.module.agent.JaegerAgent;
import net.glowcube.client.module.agent.SteinAgent;
import net.glowcube.client.module.agent.TunnelAgent;
import net.glowcube.client.module.combat.AntiKnockback;
import net.glowcube.client.module.combat.AutoBlock;
import net.glowcube.client.module.combat.AutoTotem;
import net.glowcube.client.module.combat.BedAura;
import net.glowcube.client.module.combat.Criticals;
import net.glowcube.client.module.combat.CrystalAura;
import net.glowcube.client.module.combat.KillAura;
import net.glowcube.client.module.combat.MaceAura;
import net.glowcube.client.module.combat.PvpPro;
import net.glowcube.client.module.combat.Surround;
import net.glowcube.client.module.combat.TriggerBot;
import net.glowcube.client.module.hud.AufgesammeltHud;
import net.glowcube.client.module.hud.BewegungHud;
import net.glowcube.client.module.hud.ComboHud;
import net.glowcube.client.module.hud.CpsHud;
import net.glowcube.client.module.hud.EigenerTextHud;
import net.glowcube.client.module.hud.FpsHud;
import net.glowcube.client.module.hud.Haltbarkeit;
import net.glowcube.client.module.hud.InventarHud;
import net.glowcube.client.module.hud.ItemZaehler;
import net.glowcube.client.module.hud.KeystrokesHud;
import net.glowcube.client.module.hud.KompassHud;
import net.glowcube.client.module.hud.KoordinatenHud;
import net.glowcube.client.module.hud.MausHud;
import net.glowcube.client.module.hud.PfeileHud;
import net.glowcube.client.module.hud.PingHud;
import net.glowcube.client.module.hud.ReichweiteHud;
import net.glowcube.client.module.hud.RessourcenpaketeHud;
import net.glowcube.client.module.hud.RuestungHud;
import net.glowcube.client.module.hud.ServerIpHud;
import net.glowcube.client.module.hud.SessionStatistik;
import net.glowcube.client.module.hud.SpeicherHud;
import net.glowcube.client.module.hud.SpielerzahlHud;
import net.glowcube.client.module.hud.TempoHud;
import net.glowcube.client.module.hud.TotemPops;
import net.glowcube.client.module.hud.TpsHud;
import net.glowcube.client.module.hud.TraenkeHud;
import net.glowcube.client.module.hud.UhrzeitHud;
import net.glowcube.client.module.karte.KlickTeleport;
import net.glowcube.client.module.karte.Minimap;
import net.glowcube.client.module.karte.Todespunkt;
import net.glowcube.client.module.karte.Wegpunkte;
import net.glowcube.client.module.karte.Weltkarte;
import net.glowcube.client.module.misc.AutoPlay;
import net.glowcube.client.module.misc.ClickGuiModule;
import net.glowcube.client.module.misc.Panic;
import net.glowcube.client.module.misc.SeedHunt;
import net.glowcube.client.module.misc.Spammer;
import net.glowcube.client.module.movement.AntiVoid;
import net.glowcube.client.module.movement.AutoSprint;
import net.glowcube.client.module.movement.AutoWalk;
import net.glowcube.client.module.movement.BunnyHop;
import net.glowcube.client.module.movement.ElytraFly;
import net.glowcube.client.module.movement.FastLadder;
import net.glowcube.client.module.movement.Flight;
import net.glowcube.client.module.movement.Glide;
import net.glowcube.client.module.movement.HighJump;
import net.glowcube.client.module.movement.InventoryMove;
import net.glowcube.client.module.movement.Jesus;
import net.glowcube.client.module.movement.NoFall;
import net.glowcube.client.module.movement.NoSlow;
import net.glowcube.client.module.movement.PacketFly;
import net.glowcube.client.module.movement.Scaffold;
import net.glowcube.client.module.movement.Speed;
import net.glowcube.client.module.movement.Spider;
import net.glowcube.client.module.movement.Step;
import net.glowcube.client.module.optik.EigenerName;
import net.glowcube.client.module.optik.Freelook;
import net.glowcube.client.module.optik.KeinBeaconStrahl;
import net.glowcube.client.module.optik.KeinRegen;
import net.glowcube.client.module.optik.KeinWackeln;
import net.glowcube.client.module.optik.KeineVignette;
import net.glowcube.client.module.optik.NiedrigesFeuer;
import net.glowcube.client.module.optik.TntTimer;
import net.glowcube.client.module.performance.UltraPerformance;
import net.glowcube.client.module.player.AntiAfk;
import net.glowcube.client.module.player.AutoArmor;
import net.glowcube.client.module.player.AutoEat;
import net.glowcube.client.module.player.AutoRespawn;
import net.glowcube.client.module.player.AutoTool;
import net.glowcube.client.module.player.FastPlace;
import net.glowcube.client.module.player.NoInteract;
import net.glowcube.client.module.player.XCarry;
import net.glowcube.client.module.render.EntityEsp;
import net.glowcube.client.module.render.Freecam;
import net.glowcube.client.module.render.FullBright;
import net.glowcube.client.module.render.HoleEsp;
import net.glowcube.client.module.render.Search;
import net.glowcube.client.module.render.StorageEsp;
import net.glowcube.client.module.render.Tracers;
import net.glowcube.client.module.render.Trajectories;
import net.glowcube.client.module.render.XRay;
import net.glowcube.client.module.render.Zoom;
import net.glowcube.client.module.werkzeug.Benachrichtigungen;
import net.glowcube.client.module.werkzeug.Makros;
import net.glowcube.client.module.world.AntiChunkBan;
import net.glowcube.client.module.world.FakeLag;
import net.glowcube.client.module.world.Nuker;
import net.glowcube.client.module.world.OreSim;
import net.glowcube.client.module.world.Timer;
import net.glowcube.client.module.world.VeinMiner;
import net.glowcube.client.render.Netz;
import net.glowcube.client.render.WeltRender;
import net.glowcube.client.util.BlockUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;

public final class ModuleManager {
   private final List<Module> modules = new ArrayList<>();
   private final Map<String, Module> byName = new LinkedHashMap<>();
   private final Set<Module> pending = new HashSet<>();
   private boolean warInWelt;
   public static final List<String> FEHLER = Collections.synchronizedList(new ArrayList<>());

   public ModuleManager() {
      this.add(new XRay());
      this.add(new net.glowcube.client.module.extras.ChristmasPack());
      this.add(new net.glowcube.client.module.extras.Punchy());
      this.add(new FullBright());
      this.add(new StorageEsp());
      this.add(new EntityEsp());
      this.add(new Tracers());
      this.add(new Search());
      this.add(new HoleEsp());
      this.add(new Trajectories());
      this.add(new Zoom());
      this.add(new Freecam());
      this.add(new Flight());
      this.add(new Speed());
      this.add(new Step());
      this.add(new NoFall());
      this.add(new NoSlow());
      this.add(new AutoSprint());
      this.add(new AutoWalk());
      this.add(new Scaffold());
      this.add(new Spider());
      this.add(new Glide());
      this.add(new HighJump());
      this.add(new FastLadder());
      this.add(new Jesus());
      this.add(new BunnyHop());
      this.add(new InventoryMove());
      this.add(new AntiVoid());
      this.add(new ElytraFly());
      this.add(new KillAura());
      this.add(new MaceAura());
      this.add(new TriggerBot());
      this.add(new AntiKnockback());
      this.add(new Criticals());
      this.add(new AutoTotem());
      this.add(new PvpPro());
      this.add(new AutoBlock());
      this.add(new CrystalAura());
      this.add(new BedAura());
      this.add(new Surround());
      this.add(new AutoTool());
      this.add(new AutoEat());
      this.add(new AutoRespawn());
      this.add(new AntiAfk());
      this.add(new NoInteract());
      this.add(new XCarry());
      this.add(new AutoArmor());
      this.add(new FastPlace());
      this.add(new AutoPlay());
      if (GlowCubeClient.seedCrackerFassung()) {
         this.add(new SeedHunt());
      }

      this.add(new Spammer());
      this.add(new net.glowcube.client.module.misc.MatrixHack());
      this.add(new ClickGuiModule());
      this.add(new Panic());
      this.add(new Nuker());
      this.add(new VeinMiner());
      this.add(new OreSim());
      this.add(new Timer());
      this.add(new FakeLag());
      this.add(new AntiChunkBan());
      this.add(new PacketFly());
      this.add(new UltraPerformance());
      this.add(new FpsHud());
      this.add(new CpsHud());
      this.add(new PingHud());
      this.add(new TempoHud());
      this.add(new ReichweiteHud());
      this.add(new ComboHud());
      this.add(new UhrzeitHud());
      this.add(new KoordinatenHud());
      this.add(new KeystrokesHud());
      this.add(new RuestungHud());
      this.add(new TraenkeHud());
      this.add(new KompassHud());
      this.add(new TpsHud());
      this.add(new SpeicherHud());
      this.add(new ServerIpHud());
      this.add(new SpielerzahlHud());
      this.add(new BewegungHud());
      this.add(new EigenerTextHud());
      this.add(new PfeileHud());
      this.add(new InventarHud());
      this.add(new AufgesammeltHud());
      this.add(new MausHud());
      this.add(new RessourcenpaketeHud());
      this.add(new ItemZaehler());
      this.add(new SessionStatistik());
      this.add(new Haltbarkeit());
      this.add(new TotemPops());
      this.add(new Minimap());
      this.add(new Weltkarte());
      this.add(new Wegpunkte());
      this.add(new Todespunkt());
      this.add(new KlickTeleport());
      this.add(new Benachrichtigungen());
      this.add(new Makros());
      this.add(new Freelook());
      this.add(new KeinWackeln());
      this.add(new NiedrigesFeuer());
      this.add(new KeineVignette());
      this.add(new KeinRegen());
      this.add(new EigenerName());
      this.add(new KeinBeaconStrahl());
      this.add(new TntTimer());
      this.add(new ErzAgent());
      this.add(new SteinAgent());
      this.add(new HolzAgent());
      this.add(new GuardianAgent());
      this.add(new BuilderAgent());
      this.add(new FarmAgent());
      this.add(new TunnelAgent());
      this.add(new JaegerAgent());
      this.add(new AgentUebersicht());
      this.add(new AgentZurueck());
   }

   private void add(Module module) {
      this.modules.add(module);
      this.byName.put(module.name().toLowerCase(Locale.ROOT), module);
      this.byName.putIfAbsent(kurzname(module.name()), module);
   }

   private static String kurzname(String name) {
      return name.toLowerCase(Locale.ROOT).replace(" ", "").replace("-", "");
   }

   public List<Module> all() {
      return this.modules;
   }

   public Module get(String name) {
      Module module = this.byName.get(name.toLowerCase(Locale.ROOT));
      return module != null ? module : this.byName.get(kurzname(name));
   }

   public <T extends Module> T get(Class<T> type) {
      for (Module module : this.modules) {
         if (type.isInstance(module)) {
            return type.cast(module);
         }
      }

      throw new IllegalArgumentException("Unbekanntes Modul: " + type.getName());
   }

   public List<Module> inCategory(Category category) {
      List<Module> result = new ArrayList<>();

      for (Module module : this.modules) {
         if (module.category() == category) {
            result.add(module);
         }
      }

      result.sort(Comparator.comparing(Module::name));
      return result;
   }

   public List<Module> enabled() {
      List<Module> result = new ArrayList<>();

      for (Module module : this.modules) {
         if (module.isEnabled()) {
            result.add(module);
         }
      }

      return result;
   }

   public void onTick() {
      Minecraft mc = Minecraft.getInstance();
      boolean inGame = mc.player != null && mc.level != null;
      if (!inGame) {
         this.warInWelt = false;
      } else {
         boolean geradeBetreten = !this.warInWelt;
         this.warInWelt = true;
         if (!this.pending.isEmpty()) {
            for (Module module : new ArrayList<>(this.pending)) {
               module.onEnable();
            }

            this.pending.clear();
         }

         if (geradeBetreten && GlowCubeClient.seedCrackerFassung()) {
            SeedHunt seedHunt = this.get(SeedHunt.class);
            if (seedHunt.autoStart() && !seedHunt.isEnabled()) {
               seedHunt.setEnabled(true);
            }
         }

         BlockUtils.tickBeginn();

         for (Module module : this.modules) {
            if (module.isEnabled()) {
               try {
                  module.onTick();
               } catch (Throwable var7) {
                  fehlerMelden(module, "Tick", var7);
                  module.setEnabledSilently(false);
               }
            }
         }

         BlockUtils.tickEnde();
      }
   }

   public void armLoaded() {
      for (Module module : this.modules) {
         if (module.isEnabled()) {
            this.pending.add(module);
         }
      }
   }

   public static void fehlerMelden(Module module, String wo, Throwable fehler) {
      String text = module.name() + " (" + wo + "): " + fehler;
      FEHLER.add(text);
      GlowCubeClient.LOGGER.error("GlowCube: Fehler in {} ({}) - Modul wird abgeschaltet", new Object[]{module.name(), wo, fehler});
   }

   public void onWorldRender(WeltRender render) {
      for (Module module : this.modules) {
         if (module.isEnabled()) {
            try {
               module.onWorldRender(render);
            } catch (Throwable var5) {
               fehlerMelden(module, "Render", var5);
               module.setEnabledSilently(false);
            }
         }
      }
   }

   public boolean onPacketSend(Packet<?> packet) {
      boolean abbrechen = false;

      for (Module module : this.modules) {
         if (module.isEnabled() && module.onPacketSend(packet)) {
            abbrechen = true;
         }
      }

      return abbrechen;
   }

   public boolean onPacketReceive(Packet<?> packet) {
      boolean abbrechen = false;

      for (Module module : this.modules) {
         if (module.isEnabled() && module.onPacketReceive(packet)) {
            abbrechen = true;
         }
      }

      return abbrechen;
   }

   public boolean onSendMovement() {
      boolean abbrechen = false;

      for (Module module : this.modules) {
         if (module.isEnabled()) {
            module.onSendMovement();
            if (module.blockMovementPackets()) {
               abbrechen = true;
            }
         }
      }

      return abbrechen;
   }

   public boolean blockClientMove() {
      for (Module module : this.modules) {
         if (module.isEnabled() && module.blockClientMove()) {
            return true;
         }
      }

      return false;
   }

   public boolean onBlockBreak(BlockPos pos) {
      for (Module module : this.modules) {
         if (module.isEnabled() && module.onBlockBreak(pos)) {
            return true;
         }
      }

      return false;
   }

   public boolean onBlockUse(BlockHitResult treffer, InteractionHand hand) {
      for (Module module : this.modules) {
         if (module.isEnabled() && module.onBlockUse(treffer, hand)) {
            return true;
         }
      }

      return false;
   }

   public boolean onEntityAttack(Entity ziel) {
      for (Module module : this.modules) {
         if (module.isEnabled() && module.onEntityAttack(ziel)) {
            return true;
         }
      }

      return false;
   }

   public boolean onEntityUse(Entity ziel, InteractionHand hand) {
      for (Module module : this.modules) {
         if (module.isEnabled() && module.onEntityUse(ziel, hand)) {
            return true;
         }
      }

      return false;
   }

   public void onKey(int key) {
      for (Module module : this.modules) {
         if (module.hasKey() && module.key() == key) {
            module.toggle();
            this.melden(module);
         }
      }
   }

   private void melden(Module module) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         String zustand = module.isEnabled() ? "an" : "aus";
         Netz.nachricht(Component.literal("[GlowCube] " + module.name() + ": " + zustand), true);
      }
   }

   public void onWorldLeave() {
      this.pending.clear();

      for (Module module : this.modules) {
         if (module.isEnabled()) {
            module.onDisable();
            if (module.bleibtNachWeltwechsel()) {
               this.pending.add(module);
            } else {
               module.setEnabledSilently(false);
            }
         }
      }
   }
}
