package net.glowcube.client.module.player;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BlockListSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;

public final class NoInteract extends Module {
   private final BlockListSetting abbauListe = this.register(new BlockListSetting("Nicht abbauen", "Diese Bloecke nicht anschlagen"));
   private final ModeSetting abbauArt = this.register(
      new ModeSetting("Abbau-Liste", "Schwarz sperrt die Liste, Weiss erlaubt nur sie", "Schwarzliste", "Schwarzliste", "Weissliste", "Aus")
   );
   private final BlockListSetting klickListe = this.register(
      new BlockListSetting(
         "Nicht anklicken",
         "Diese Bloecke nicht benutzen",
         "white_bed",
         "orange_bed",
         "magenta_bed",
         "light_blue_bed",
         "yellow_bed",
         "lime_bed",
         "pink_bed",
         "gray_bed",
         "light_gray_bed",
         "cyan_bed",
         "purple_bed",
         "blue_bed",
         "brown_bed",
         "green_bed",
         "red_bed",
         "black_bed",
         "respawn_anchor"
      )
   );
   private final ModeSetting klickArt = this.register(
      new ModeSetting("Klick-Liste", "Schwarz sperrt die Liste, Weiss erlaubt nur sie", "Schwarzliste", "Schwarzliste", "Weissliste", "Aus")
   );
   private final ModeSetting klickHand = this.register(
      new ModeSetting("Klick-Hand", "Eine ganze Hand sperren, unabhaengig vom Block", "Keine", "Keine", "Haupthand", "Nebenhand", "Beide")
   );
   private final BlockListSetting schlagListe = this.register(new BlockListSetting("Nicht schlagen", "Diese Wesen nicht angreifen").fuerWesen());
   private final ModeSetting schlagArt = this.register(
      new ModeSetting("Schlag-Liste", "Schwarz sperrt die Liste, Weiss erlaubt nur sie", "Schwarzliste", "Schwarzliste", "Weissliste", "Aus")
   );
   private final BlockListSetting wesenKlickListe = this.register(new BlockListSetting("Wesen nicht anklicken", "Diese Wesen nicht benutzen").fuerWesen());
   private final ModeSetting wesenKlickArt = this.register(
      new ModeSetting("Wesen-Klick-Liste", "Schwarz sperrt die Liste, Weiss erlaubt nur sie", "Schwarzliste", "Schwarzliste", "Weissliste", "Aus")
   );
   private final ModeSetting wesenKlickHand = this.register(
      new ModeSetting("Wesen-Klick-Hand", "Eine ganze Hand sperren, unabhaengig vom Wesen", "Keine", "Keine", "Haupthand", "Nebenhand", "Beide")
   );
   private final ModeSetting babys = this.register(new ModeSetting("Babys", "Jungtiere verschonen", "Keine", "Keine", "Schlagen", "Anklicken", "Beides"));
   private final ModeSetting benannt = this.register(
      new ModeSetting("Benannte", "Wesen mit Namensschild verschonen", "Keine", "Keine", "Schlagen", "Anklicken", "Beides")
   );

   public NoInteract() {
      super("NoInteract", "Sperrt einzelne Arten von Klicks und Schlaegen", Category.PLAYER);
   }

   @Override
   public boolean onBlockBreak(BlockPos pos) {
      return !this.darfAbbauen(pos);
   }

   @Override
   public boolean onBlockUse(BlockHitResult treffer, InteractionHand hand) {
      return !this.darfKlicken(treffer, hand);
   }

   @Override
   public boolean onEntityAttack(Entity ziel) {
      return !this.darfSchlagen(ziel);
   }

   @Override
   public boolean onEntityUse(Entity ziel, InteractionHand hand) {
      return !this.darfWesenKlicken(ziel, hand);
   }

   private boolean listeErlaubt(ModeSetting art, boolean drauf) {
      if (art.is("Aus")) {
         return true;
      } else {
         return art.is("Schwarzliste") ? !drauf : drauf;
      }
   }

   private boolean handGesperrt(ModeSetting art, InteractionHand hand) {
      return art.is("Beide") || art.is("Haupthand") && hand == InteractionHand.MAIN_HAND || art.is("Nebenhand") && hand == InteractionHand.OFF_HAND;
   }

   private boolean darfAbbauen(BlockPos pos) {
      String id = BuiltInRegistries.BLOCK.getKey(this.level().getBlockState(pos).getBlock()).toString();
      return this.listeErlaubt(this.abbauArt, this.abbauListe.contains(id));
   }

   private boolean darfKlicken(BlockHitResult treffer, InteractionHand hand) {
      if (this.handGesperrt(this.klickHand, hand)) {
         return false;
      } else {
         String id = BuiltInRegistries.BLOCK.getKey(this.level().getBlockState(treffer.getBlockPos()).getBlock()).toString();
         return this.listeErlaubt(this.klickArt, this.klickListe.contains(id));
      }
   }

   private boolean darfSchlagen(Entity ziel) {
      return !this.babyGesperrt(this.babys, ziel, true) && !this.benanntGesperrt(ziel, true)
         ? this.listeErlaubt(this.schlagArt, this.schlagListe.contains(typId(ziel)))
         : false;
   }

   private boolean darfWesenKlicken(Entity ziel, InteractionHand hand) {
      if (this.handGesperrt(this.wesenKlickHand, hand)) {
         return false;
      } else {
         return !this.babyGesperrt(this.babys, ziel, false) && !this.benanntGesperrt(ziel, false)
            ? this.listeErlaubt(this.wesenKlickArt, this.wesenKlickListe.contains(typId(ziel)))
            : false;
      }
   }

   private boolean babyGesperrt(ModeSetting art, Entity ziel, boolean schlag) {
      boolean gilt = art.is("Beides") || art.is(schlag ? "Schlagen" : "Anklicken");
      return gilt && ziel instanceof AgeableMob tier && tier.isBaby();
   }

   private boolean benanntGesperrt(Entity ziel, boolean schlag) {
      boolean gilt = this.benannt.is("Beides") || this.benannt.is(schlag ? "Schlagen" : "Anklicken");
      return gilt && ziel.hasCustomName();
   }

   private static String typId(Entity ziel) {
      return BuiltInRegistries.ENTITY_TYPE.getKey(ziel.getType()).toString();
   }
}
