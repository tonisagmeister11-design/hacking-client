package net.glowcube.client.module.player;

import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.module.combat.KillAura;
import net.glowcube.client.util.FindItemResult;
import net.glowcube.client.util.InvUtils;
import net.glowcube.client.util.SlotUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

public final class AutoEat extends Module {
   private final ModeSetting schwelle = this.register(
      new ModeSetting("Schwelle", "Wonach das Essen ausgeloest wird", "Eines", "Leben", "Hunger", "Eines", "Beide")
   );
   private final NumberSetting lebenSchwelle = this.register(new NumberSetting("Leben", "Ab wie wenig Leben gegessen wird", 10.0, 1.0, 19.0, 1.0));
   private final NumberSetting hungerSchwelle = this.register(new NumberSetting("Hunger", "Ab wie wenig Hunger gegessen wird", 16.0, 1.0, 19.0, 1.0));
   private final ModeSetting bevorzugung = this.register(
      new ModeSetting("Bevorzugung", "Was das beste Essen ausmacht", "Saettigung", "Saettigung", "Naehrwert")
   );
   private final BooleanSetting imRucksack = this.register(new BooleanSetting("Im Rucksack suchen", "Auch ausserhalb der Hotbar nach Essen suchen", false));
   private final BooleanSetting killAuraPausieren = this.register(
      new BooleanSetting("KillAura pausieren", "KillAura waehrend des Essens kurz stilllegen", true)
   );
   private static final String[] GESPERRT = new String[]{
      "enchanted_golden_apple", "golden_apple", "chorus_fruit", "poisonous_potato", "pufferfish", "chicken", "rotten_flesh", "spider_eye", "suspicious_stew"
   };
   private boolean isst;
   private int platz;
   private int vorherigerPlatz;
   private boolean killAuraWarAn;

   public AutoEat() {
      super("AutoEat", "Isst von selbst, wenn es eng wird", Category.PLAYER);
   }

   @Override
   public void onDisable() {
      if (this.isst) {
         this.aufhoeren();
      }
   }

   @Override
   public void onTick() {
      if (this.inGame()) {
         if (this.isst) {
            if (!this.sollteEssen()) {
               this.aufhoeren();
            } else {
               if (nahrung(this.player().getInventory().getItem(this.platz)) == null) {
                  int neu = this.platzSuchen();
                  if (neu == -1) {
                     this.aufhoeren();
                     return;
                  }

                  this.wechseln(neu);
               }

               this.essen();
            }
         } else {
            if (this.sollteEssen()) {
               this.anfangen();
            }
         }
      }
   }

   private void anfangen() {
      this.vorherigerPlatz = this.player().getInventory().getSelectedSlot();
      this.essen();
      if (this.killAuraPausieren.get()) {
         KillAura killAura = GlowCubeClient.modules().get(KillAura.class);
         this.killAuraWarAn = killAura.isEnabled();
         if (this.killAuraWarAn) {
            killAura.setEnabled(false);
         }
      }
   }

   private void essen() {
      if (this.wechseln(this.platz)) {
         mc.options.keyUse.setDown(true);
         this.isst = true;
      }
   }

   private void aufhoeren() {
      if (this.vorherigerPlatz != 40) {
         this.wechseln(this.vorherigerPlatz);
      }

      mc.options.keyUse.setDown(false);
      this.isst = false;
      if (this.killAuraPausieren.get() && this.killAuraWarAn) {
         GlowCubeClient.modules().get(KillAura.class).setEnabled(true);
         this.killAuraWarAn = false;
      }
   }

   private boolean wechseln(int ziel) {
      if (ziel == 40) {
         this.platz = 40;
         return true;
      } else if (SlotUtils.istHotbar(ziel)) {
         InvUtils.tausche(ziel, false);
         this.platz = ziel;
         return true;
      } else {
         FindItemResult leer = InvUtils.finde(ItemStack::isEmpty, 0, 8);
         if (!leer.found()) {
            return false;
         } else {
            InvUtils.verschieben().von(ziel).nachHotbar(leer.slot());
            InvUtils.tausche(leer.slot(), false);
            this.platz = leer.slot();
            return true;
         }
      }
   }

   public boolean sollteEssen() {
      boolean lebenKnapp = this.player().getHealth() <= this.lebenSchwelle.get();
      boolean hungerKnapp = this.player().getFoodData().getFoodLevel() <= this.hungerSchwelle.get();
      if (!this.schwelleErfuellt(lebenKnapp, hungerKnapp)) {
         return false;
      } else {
         this.platz = this.platzSuchen();
         if (this.platz == -1) {
            return false;
         } else {
            FoodProperties essen = nahrung(this.player().getInventory().getItem(this.platz));
            return essen == null ? false : this.player().getFoodData().needsFood() || essen.canAlwaysEat();
         }
      }
   }

   private boolean schwelleErfuellt(boolean leben, boolean hunger) {
      String var3 = this.schwelle.get();

      return switch (var3) {
         case "Leben" -> leben;
         case "Hunger" -> hunger;
         case "Beide" -> leben && hunger;
         default -> leben || hunger;
      };
   }

   private int platzSuchen() {
      ItemStack neben = this.player().getOffhandItem();
      if (nahrung(neben) != null && !gesperrt(neben)) {
         return 40;
      } else {
         int inHotbar = this.bestesEssen(0, 8);
         if (inHotbar != -1) {
            return inHotbar;
         } else {
            return this.imRucksack.get() ? this.bestesEssen(9, 35) : -1;
         }
      }
   }

   private int bestesEssen(int von, int bis) {
      int bester = -1;
      float bestwert = -1.0F;

      for (int i = von; i <= bis; i++) {
         ItemStack stack = this.player().getInventory().getItem(i);
         FoodProperties essen = nahrung(stack);
         if (essen != null && !gesperrt(stack)) {
            float wert = this.bevorzugung.is("Naehrwert") ? essen.nutrition() : essen.saturation();
            if (wert > bestwert) {
               bestwert = wert;
               bester = i;
            }
         }
      }

      return bester;
   }

   private static FoodProperties nahrung(ItemStack stack) {
      return (FoodProperties)stack.get(DataComponents.FOOD);
   }

   private static boolean gesperrt(ItemStack stack) {
      String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();

      for (String eintrag : GESPERRT) {
         if (eintrag.equals(id)) {
            return true;
         }
      }

      return false;
   }

   @Override
   public String hudSuffix() {
      return this.isst ? "isst" : null;
   }
}
