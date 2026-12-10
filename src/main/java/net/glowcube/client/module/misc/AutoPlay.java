package net.glowcube.client.module.misc;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.module.combat.KillAura;
import net.glowcube.client.module.player.AutoEat;
import net.glowcube.client.module.player.AutoTool;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.BlockUtils;
import net.glowcube.client.util.Crafting;
import net.glowcube.client.util.FindItemResult;
import net.glowcube.client.util.InvUtils;
import net.glowcube.client.util.Navigation;
import net.glowcube.client.util.Rotations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class AutoPlay extends Module {
   private final BooleanSetting verteidigen = this.register(
      new BooleanSetting("Verteidigen", "Bei Angriff KillAura einschalten und aufs Schwert wechseln", true)
   );
   private final NumberSetting reichweite = this.register(
      new NumberSetting("Reichweite", "Wie nah der Angreifer noch sein muss, um zurueckgeschlagen zu werden", 6.0, 3.0, 16.0, 1.0)
   );
   private final NumberSetting nachlauf = this.register(
      new NumberSetting("Nachlauf", "Ticks, die nach dem letzten Treffer noch zurueckgeschlagen wird", 60.0, 0.0, 200.0, 5.0)
   );
   private final BooleanSetting essen = this.register(new BooleanSetting("Essen", "AutoEat mitlaufen lassen", true));
   private final BooleanSetting werkzeug = this.register(new BooleanSetting("Werkzeug", "AutoTool mitlaufen lassen", true));
   private final BooleanSetting sammeln = this.register(new BooleanSetting("Sammeln", "Nur das in Reichweite abbauen, was laut Bedarf fehlt", true));
   private final BooleanSetting laufen = this.register(
      new BooleanSetting("Laufen", "Zum fehlenden Rohstoff hinlaufen (experimentell, offenes Gelaende)", false)
   );
   private final NumberSetting suchweite = this.register(
      new NumberSetting("Suchweite", "Wie weit nach dem Rohstoff gesucht wird, um hinzulaufen", 20.0, 8.0, 48.0, 1.0)
   );
   private final BooleanSetting craften = this.register(
      new BooleanSetting("Craften", "Aus dem Gesammelten Planken, Stiele, Werkbank und Werkzeug herstellen", true)
   );
   private final BooleanSetting werkbankStellen = this.register(
      new BooleanSetting("Werkbank aufstellen", "Werkbank selbst hinsetzen und oeffnen (experimentell, nur auf festem Boden)", true)
   );
   private final ModeSetting zielStufe = this.register(
      new ModeSetting("Zielstufe", "Bis zu welcher Werkzeugstufe von selbst gesammelt wird", "Stein", "Holz", "Stein")
   );
   private final NumberSetting minEssen = this.register(new NumberSetting("Essen-Vorrat", "Wie viel Essen dabei sein soll", 8.0, 0.0, 64.0, 1.0));
   private final NumberSetting minHolz = this.register(new NumberSetting("Holz-Vorrat", "Wie viele Holzbloecke dabei sein sollen", 8.0, 0.0, 64.0, 1.0));
   private final NumberSetting minStein = this.register(new NumberSetting("Stein-Vorrat", "Wie viel Pflasterstein dabei sein soll", 16.0, 0.0, 64.0, 1.0));
   private boolean killAuraVonUns;
   private boolean autoEatVonUns;
   private boolean autoToolVonUns;
   private LivingEntity aktiverAngreifer;
   private boolean holzSammeln;
   private boolean steinSammeln;
   private List<String> fehltListe = List.of();
   private int bHacke;
   private int bSchwert;
   private int bAxt;
   private int bHolz;
   private int bPlanken;
   private int bStiele;
   private int bStein;
   private int bZiel = 3;
   private boolean hatWerkbank;
   private int craftPause;
   private BlockPos laufZiel;
   private int suchPause;
   private boolean wirLaufen;
   private static final Set<String> STEIN = Set.of(
      "stone",
      "cobblestone",
      "deepslate",
      "cobbled_deepslate",
      "tuff",
      "andesite",
      "diorite",
      "granite",
      "coal_ore",
      "deepslate_coal_ore",
      "iron_ore",
      "deepslate_iron_ore",
      "copper_ore",
      "deepslate_copper_ore",
      "gold_ore",
      "deepslate_gold_ore",
      "redstone_ore",
      "deepslate_redstone_ore",
      "lapis_ore",
      "deepslate_lapis_ore",
      "diamond_ore",
      "deepslate_diamond_ore"
   );
   private static final String[] NAME = new String[]{"nichts", "Holz", "Gold", "Stein", "Eisen", "Diamant", "Netherit"};

   public AutoPlay() {
      super("AutoPlay", "Haelt dich am Leben und verteidigt dich von selbst", Category.MISC);
   }

   @Override
   public void onEnable() {
      this.killAuraVonUns = false;
      this.autoEatVonUns = false;
      this.autoToolVonUns = false;
      this.aktiverAngreifer = null;
      if (this.inGame()) {
         this.bedarfErmitteln();
         String was = this.fehltListe.isEmpty() ? "Nichts fehlt - alles beisammen." : "Es fehlt: " + String.join(", ", this.fehltListe) + ".";
         Netz.nachricht(
            Component.literal(
               "[AutoPlay] Stand: "
                  + this.werkzeugStufe()
                  + "-Werkzeug. "
                  + was
                  + " Planken/Stiele/Werkbank craftet es selbst; fuer Werkzeug eine Werkbank aufstellen und anklicken."
            ),
            false
         );
      }
   }

   @Override
   public void onDisable() {
      Navigation.stopp();
      KillAura.nurZiel(null);
      this.setzeModul(KillAura.class, false, this.killAuraVonUns);
      this.setzeModul(AutoEat.class, false, this.autoEatVonUns);
      this.setzeModul(AutoTool.class, false, this.autoToolVonUns);
      this.killAuraVonUns = this.autoEatVonUns = this.autoToolVonUns = false;
   }

   @Override
   public void onTick() {
      if (this.inGame()) {
         this.autoEatVonUns = this.halteAn(AutoEat.class, this.essen.get(), this.autoEatVonUns);
         this.autoToolVonUns = this.halteAn(AutoTool.class, this.werkzeug.get(), this.autoToolVonUns);
         if (this.verteidigen.get()) {
            this.verteidigung();
         } else if (this.killAuraVonUns) {
            KillAura.nurZiel(null);
            this.setzeModul(KillAura.class, false, true);
            this.killAuraVonUns = false;
         }

         this.bedarfErmitteln();
         if (this.sammeln.get() && (this.holzSammeln || this.steinSammeln)) {
            BlockPos inReich = this.naechsterInReichweite();
            if (inReich != null) {
               this.laufenBeenden();
               this.sammleBei(inReich);
            } else if (this.laufen.get()) {
               this.zumRohstoffLaufen();
               this.wirLaufen = true;
            } else {
               this.laufenBeenden();
            }
         } else {
            this.laufenBeenden();
         }

         if (this.craften.get()) {
            this.craftSchritt();
         }
      }
   }

   private void verteidigung() {
      LivingEntity angreifer = this.angreiferErmitteln();
      KillAura killAura = GlowCubeClient.modules().get(KillAura.class);
      if (angreifer != null) {
         KillAura.nurZiel(angreifer);
         if (!killAura.isEnabled()) {
            killAura.setEnabled(true);
            this.killAuraVonUns = true;
         }

         this.aktiverAngreifer = angreifer;
      } else {
         KillAura.nurZiel(null);
         if (this.killAuraVonUns && killAura.isEnabled()) {
            killAura.setEnabled(false);
            this.killAuraVonUns = false;
         }

         this.aktiverAngreifer = null;
      }
   }

   private LivingEntity angreiferErmitteln() {
      LivingEntity letzter = this.player().getLastHurtByMob();
      if (letzter != null && letzter.isAlive() && letzter != this.player()) {
         int her = this.player().tickCount - this.player().getLastHurtByMobTimestamp();
         if (her >= 0 && her <= this.nachlauf.getInt()) {
            return letzter.distanceTo(this.player()) > this.reichweite.get() ? null : letzter;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private void sammleBei(BlockPos ziel) {
      Rotations.rotate(Rotations.getYaw(ziel), Rotations.getPitch(ziel), 30, () -> BlockUtils.abbauen(ziel, true));
   }

   private void laufenBeenden() {
      if (this.wirLaufen) {
         Navigation.stopp();
         this.wirLaufen = false;
      }
   }

   private BlockPos naechsterInReichweite() {
      BlockPos mitte = this.player().blockPosition();
      BlockPos bester = null;
      double naechste = Double.MAX_VALUE;
      MutableBlockPos probe = new MutableBlockPos();

      for (int dx = -5; dx <= 5; dx++) {
         for (int dy = -5; dy <= 5; dy++) {
            for (int dz = -5; dz <= 5; dz++) {
               probe.set(mitte.getX() + dx, mitte.getY() + dy, mitte.getZ() + dz);
               BlockState zustand = this.level().getBlockState(probe);
               if (!zustand.isAir() && this.gesucht(zustand)) {
                  double abstand = this.player().getEyePosition().distanceToSqr(probe.getX() + 0.5, probe.getY() + 0.5, probe.getZ() + 0.5);
                  if (abstand <= 20.25 && abstand < naechste && BlockUtils.kannAbbauen(probe)) {
                     naechste = abstand;
                     bester = probe.immutable();
                  }
               }
            }
         }
      }

      return bester;
   }

   private void zumRohstoffLaufen() {
      if (this.laufZiel != null) {
         BlockState z = this.level().getBlockState(this.laufZiel);
         if (z.isAir() || !this.gesucht(z)) {
            this.laufZiel = null;
         }
      }

      if (this.laufZiel == null && this.suchPause <= 0) {
         this.laufZiel = this.naechsterRohstoff();
         this.suchPause = 20;
      }

      if (this.suchPause > 0) {
         this.suchPause--;
      }

      if (this.laufZiel == null) {
         Navigation.stopp();
      } else {
         Navigation.laufeZu(this.laufZiel);
      }
   }

   private BlockPos naechsterRohstoff() {
      BlockPos mitte = this.player().blockPosition();
      int w = this.suchweite.getInt();
      int h = Math.min(w, 12);
      BlockPos bester = null;
      double naechste = Double.MAX_VALUE;
      MutableBlockPos probe = new MutableBlockPos();

      for (int dx = -w; dx <= w; dx++) {
         for (int dz = -w; dz <= w; dz++) {
            for (int dy = -h; dy <= h; dy++) {
               probe.set(mitte.getX() + dx, mitte.getY() + dy, mitte.getZ() + dz);
               BlockState zustand = this.level().getBlockState(probe);
               if (!zustand.isAir() && this.gesucht(zustand) && BlockUtils.kannAbbauen(probe)) {
                  double abstand = probe.distToCenterSqr(this.player().getX(), this.player().getY(), this.player().getZ());
                  if (abstand < naechste) {
                     naechste = abstand;
                     bester = probe.immutable();
                  }
               }
            }
         }
      }

      return bester;
   }

   private boolean gesucht(BlockState zustand) {
      String id = BuiltInRegistries.BLOCK.getKey(zustand.getBlock()).getPath();
      return this.holzSammeln && id.endsWith("_log") ? true : this.steinSammeln && STEIN.contains(id);
   }

   private void craftSchritt() {
      if (this.craftPause > 0) {
         this.craftPause--;
      } else {
         boolean werkzeugFehlt = this.bHacke < this.bZiel || this.bSchwert < this.bZiel || this.bAxt < this.bZiel;
         if (this.player().containerMenu instanceof CraftingMenu) {
            Crafting.Rezept ziel = this.naechstesWerkzeug();
            if (ziel != null) {
               Crafting.craften(ziel);
               this.craftPause = 10;
            } else {
               this.player().closeContainer();
            }
         } else if (werkzeugFehlt) {
            if (this.bPlanken < 4 && this.bHolz >= 1) {
               Crafting.craften(Crafting.PLANKEN_AUS_HOLZ);
               this.craftPause = 10;
            } else if (this.bStiele < 2 && this.bPlanken >= 2) {
               Crafting.craften(Crafting.STIELE);
               this.craftPause = 10;
            } else if (!this.hatWerkbank && this.bPlanken >= 4) {
               Crafting.craften(Crafting.WERKBANK);
               this.craftPause = 10;
            } else {
               if (this.werkbankStellen.get() && this.hatWerkbank && this.bStiele >= 2) {
                  this.werkbankBereitstellen();
               }
            }
         }
      }
   }

   private void werkbankBereitstellen() {
      BlockPos vorhanden = this.werkbankInDerNaehe();
      if (vorhanden != null) {
         this.oeffneWerkbank(vorhanden);
         this.craftPause = 10;
      } else {
         Direction blick = this.player().getDirection();
         BlockPos davor = this.player().blockPosition().relative(blick);
         if (this.level().getBlockState(davor).canBeReplaced()) {
            if (!this.level().getBlockState(davor.below()).isAir()) {
               FindItemResult fund = InvUtils.findeInHotbar(stack -> stack.is(Items.CRAFTING_TABLE));
               if (fund.found()) {
                  BlockUtils.setzen(davor, fund, true, 50, true, true);
                  this.craftPause = 10;
               }
            }
         }
      }
   }

   private BlockPos werkbankInDerNaehe() {
      BlockPos mitte = this.player().blockPosition();

      for (int dx = -2; dx <= 2; dx++) {
         for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -2; dz <= 2; dz++) {
               BlockPos pos = mitte.offset(dx, dy, dz);
               if (this.level().getBlockState(pos).is(Blocks.CRAFTING_TABLE)
                  && this.player().getEyePosition().distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 20.25) {
                  return pos;
               }
            }
         }
      }

      return null;
   }

   private void oeffneWerkbank(BlockPos pos) {
      Vec3 mitte = Vec3.atCenterOf(pos);
      BlockHitResult treffer = new BlockHitResult(mitte, Direction.UP, pos, false);
      Rotations.rotate(Rotations.getYaw(pos), Rotations.getPitch(pos), 30, () -> BlockUtils.benutzen(treffer, InteractionHand.MAIN_HAND, true));
   }

   private Crafting.Rezept naechstesWerkzeug() {
      boolean stein = this.bZiel >= 3;
      if (this.bHacke < this.bZiel) {
         return stein && this.bHacke >= 1 ? Crafting.steinHacke : Crafting.holzHacke;
      } else if (this.bSchwert < this.bZiel) {
         return stein && this.bSchwert >= 1 ? Crafting.steinSchwert : Crafting.holzSchwert;
      } else if (this.bAxt >= this.bZiel) {
         return null;
      } else {
         return stein && this.bAxt >= 1 ? Crafting.steinAxt : Crafting.holzAxt;
      }
   }

   private void bedarfErmitteln() {
      int ziel = this.zielStufe.is("Holz") ? 1 : 3;
      int hacke = 0;
      int schwert = 0;
      int axt = 0;
      int holz = 0;
      int planken = 0;
      int stiele = 0;
      int stein = 0;
      int essenZahl = 0;
      this.hatWerkbank = false;

      for (int i = 0; i < this.player().getInventory().getContainerSize(); i++) {
         ItemStack stack = this.player().getInventory().getItem(i);
         if (!stack.isEmpty()) {
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            int menge = stack.getCount();
            int rang = stufeAus(id);
            if (id.endsWith("_pickaxe")) {
               hacke = Math.max(hacke, rang);
            } else if (id.endsWith("_sword")) {
               schwert = Math.max(schwert, rang);
            } else if (id.endsWith("_axe")) {
               axt = Math.max(axt, rang);
            } else if (id.endsWith("_log")) {
               holz += menge;
            } else if (id.endsWith("_planks")) {
               planken += menge;
            } else if (id.equals("stick")) {
               stiele += menge;
            } else if (id.equals("cobblestone") || id.equals("cobbled_deepslate")) {
               stein += menge;
            } else if (id.equals("crafting_table")) {
               this.hatWerkbank = true;
            }

            if (stack.get(DataComponents.FOOD) != null) {
               essenZahl += menge;
            }
         }
      }

      this.bHacke = hacke;
      this.bSchwert = schwert;
      this.bAxt = axt;
      this.bHolz = holz;
      this.bPlanken = planken;
      this.bStiele = stiele;
      this.bStein = stein;
      this.bZiel = ziel;
      List<String> fehlt = new ArrayList<>();
      this.holzSammeln = false;
      this.steinSammeln = false;
      this.pruefeWerkzeug("Spitzhacke", hacke, ziel, fehlt);
      this.pruefeWerkzeug("Schwert", schwert, ziel, fehlt);
      this.pruefeWerkzeug("Axt", axt, ziel, fehlt);
      boolean werkzeugFehlt = hacke < ziel || schwert < ziel || axt < ziel;
      if (werkzeugFehlt && holz == 0 && planken == 0 && stiele == 0) {
         this.holzSammeln = true;
      }

      if (holz < this.minHolz.getInt()) {
         fehlt.add("Holz (" + (this.minHolz.getInt() - holz) + " fehlen)");
         this.holzSammeln = true;
      }

      if (ziel >= 3 && stein < this.minStein.getInt()) {
         fehlt.add("Stein (" + (this.minStein.getInt() - stein) + " fehlen)");
         this.steinSammeln = true;
      }

      if (essenZahl < this.minEssen.getInt()) {
         fehlt.add("Essen (" + (this.minEssen.getInt() - essenZahl) + " fehlen)");
      }

      this.fehltListe = fehlt;
   }

   private void pruefeWerkzeug(String name, int stufe, int ziel, List<String> fehlt) {
      if (stufe < ziel) {
         if (stufe == 0) {
            fehlt.add("Holz-" + name);
            this.holzSammeln = true;
         } else if (ziel >= 3) {
            fehlt.add("Stein-" + name);
            this.steinSammeln = true;
         }
      }
   }

   private <T extends Module> boolean halteAn(Class<T> art, boolean gewuenscht, boolean vonUns) {
      T modul = GlowCubeClient.modules().get(art);
      if (gewuenscht) {
         if (!modul.isEnabled()) {
            modul.setEnabled(true);
            return true;
         } else {
            return vonUns;
         }
      } else {
         if (vonUns && modul.isEnabled()) {
            modul.setEnabled(false);
         }

         return false;
      }
   }

   private <T extends Module> void setzeModul(Class<T> art, boolean an, boolean nurWennVonUns) {
      if (nurWennVonUns) {
         T modul = GlowCubeClient.modules().get(art);
         if (modul.isEnabled() != an) {
            modul.setEnabled(an);
         }
      }
   }

   private String werkzeugStufe() {
      int besteSchaufel = 0;
      int besteWaffe = 0;

      for (int i = 0; i < this.player().getInventory().getContainerSize(); i++) {
         ItemStack stack = this.player().getInventory().getItem(i);
         if (!stack.isEmpty()) {
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            int rang = stufeAus(id);
            if (rang != 0) {
               if (id.endsWith("_pickaxe")) {
                  besteSchaufel = Math.max(besteSchaufel, rang);
               }

               if (id.endsWith("_sword") || id.endsWith("_axe")) {
                  besteWaffe = Math.max(besteWaffe, rang);
               }
            }
         }
      }

      int hoechste = Math.max(besteSchaufel, besteWaffe);
      return NAME[hoechste];
   }

   private static int stufeAus(String id) {
      if (id.startsWith("wooden_")) {
         return 1;
      } else if (id.startsWith("golden_")) {
         return 2;
      } else if (id.startsWith("stone_")) {
         return 3;
      } else if (id.startsWith("iron_")) {
         return 4;
      } else if (id.startsWith("diamond_")) {
         return 5;
      } else {
         return id.startsWith("netherite_") ? 6 : 0;
      }
   }

   @Override
   public String hudSuffix() {
      if (this.aktiverAngreifer != null) {
         return "Notwehr";
      } else {
         return this.fehltListe.isEmpty() ? this.werkzeugStufe() + ", fertig" : "braucht " + this.fehltListe.size();
      }
   }
}
