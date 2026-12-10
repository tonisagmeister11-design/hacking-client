package net.glowcube.client.util;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.mixin.CountPlacementAccessor;
import net.glowcube.client.mixin.HeightRangePlacementAccessor;
import net.glowcube.client.mixin.RarityFilterAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.data.worldgen.placement.OrePlacements;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.FeatureSorter.StepFeatureData;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.AbstractOreFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.ScatteredOreFeature;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class Erz {
   public final Erz.Art art;
   public final int schritt;
   public final int stelle;
   public IntProvider anzahl = ConstantInt.of(1);
   public HeightProvider hoehe;
   public VerticalAnchor.Context hoehenRahmen;
   public float seltenheit = 1.0F;
   public float verwerfenAnLuft;
   public int groesse;
   public boolean zerstreut;
   private static final Map<String, float[]> VANILLA = Map.ofEntries(
      Map.entry("ore_coal_upper", new float[]{17.0F, 0.0F}),
      Map.entry("ore_coal_lower", new float[]{17.0F, 0.5F}),
      Map.entry("ore_iron_upper", new float[]{9.0F, 0.0F}),
      Map.entry("ore_iron_middle", new float[]{9.0F, 0.0F}),
      Map.entry("ore_iron_small", new float[]{4.0F, 0.0F}),
      Map.entry("ore_gold", new float[]{9.0F, 0.5F}),
      Map.entry("ore_gold_lower", new float[]{9.0F, 0.5F}),
      Map.entry("ore_gold_extra", new float[]{9.0F, 0.0F}),
      Map.entry("ore_redstone", new float[]{8.0F, 0.0F}),
      Map.entry("ore_redstone_lower", new float[]{8.0F, 0.0F}),
      Map.entry("ore_diamond", new float[]{4.0F, 0.5F}),
      Map.entry("ore_diamond_medium", new float[]{8.0F, 0.5F}),
      Map.entry("ore_diamond_large", new float[]{12.0F, 0.7F}),
      Map.entry("ore_diamond_buried", new float[]{8.0F, 1.0F}),
      Map.entry("ore_lapis", new float[]{7.0F, 0.0F}),
      Map.entry("ore_lapis_buried", new float[]{7.0F, 1.0F}),
      Map.entry("ore_copper", new float[]{10.0F, 0.0F}),
      Map.entry("ore_copper_large", new float[]{20.0F, 0.0F}),
      Map.entry("ore_emerald", new float[]{3.0F, 0.0F}),
      Map.entry("ore_gold_nether", new float[]{10.0F, 0.0F}),
      Map.entry("ore_gold_deltas", new float[]{10.0F, 0.0F}),
      Map.entry("ore_quartz_nether", new float[]{14.0F, 0.0F}),
      Map.entry("ore_quartz_deltas", new float[]{14.0F, 0.0F}),
      Map.entry("ore_ancient_debris_large", new float[]{3.0F, 1.0F}),
      Map.entry("ore_debris_small", new float[]{2.0F, 1.0F}),
      Map.entry("ore_ancient_debris_small", new float[]{2.0F, 1.0F})
   );

   private Erz(PlacedFeature merkmal, String name, int schritt, int stelle, Erz.Art art) {
      this.art = art;
      this.schritt = schritt;
      this.stelle = stelle;
      int unten = Minecraft.getInstance().level.getMinY();
      int hoch = Minecraft.getInstance().level.dimensionType().logicalHeight();
      this.hoehenRahmen = new VerticalAnchor.Context(unten, hoch, Minecraft.getInstance().level.getSeaLevel());

      for (PlacementModifier regel : merkmal.placement()) {
         if (regel instanceof CountPlacement) {
            this.anzahl = ((CountPlacementAccessor)regel).glowcube$anzahl();
         } else if (regel instanceof HeightRangePlacement) {
            this.hoehe = ((HeightRangePlacementAccessor)regel).glowcube$hoehe();
         } else if (regel instanceof RarityFilter) {
            this.seltenheit = ((RarityFilterAccessor)regel).glowcube$haeufigkeit();
         }
      }

      Feature erzMerkmal = (Feature)merkmal.feature().value();
      if (!(erzMerkmal instanceof AbstractOreFeature)) {
         throw new IllegalStateException("Kein Erzmerkmal: " + merkmal);
      } else {
         this.zerstreut = erzMerkmal instanceof ScatteredOreFeature;
         float[] rueckfall = VANILLA.getOrDefault(name, new float[]{8.0F, 0.0F});
         this.groesse = (int)rueckfall[0];
         this.verwerfenAnLuft = rueckfall[1];
         List<Field> ganz = new ArrayList<>();
         List<Field> komma = new ArrayList<>();

         for (Class<?> k = erzMerkmal.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
               if (!Modifier.isStatic(f.getModifiers())) {
                  if (f.getType() == int.class) {
                     ganz.add(f);
                  } else if (f.getType() == float.class) {
                     komma.add(f);
                  }
               }
            }
         }

         try {
            if (ganz.size() == 1) {
               ganz.get(0).setAccessible(true);
               this.groesse = ganz.get(0).getInt(erzMerkmal);
            }

            if (komma.size() == 1) {
               komma.get(0).setAccessible(true);
               this.verwerfenAnLuft = komma.get(0).getFloat(erzMerkmal);
            }
         } catch (RuntimeException | ReflectiveOperationException var17) {
            this.groesse = (int)rueckfall[0];
            this.verwerfenAnLuft = rueckfall[1];
         }
      }
   }

   public static Map<ResourceKey<Biome>, List<Erz>> verzeichnis(String dimension) {
      Provider verzeichnis = VanillaRegistries.createWorldLookup();
      RegistryLookup<PlacedFeature> merkmale = verzeichnis.lookupOrThrow(Registries.PLACED_FEATURE);
      Map<ResourceKey<LevelStem>, LevelStem> dimensionen = ((WorldPreset)verzeichnis.lookupOrThrow(Registries.WORLD_PRESET)
            .getOrThrow(WorldPresets.NORMAL)
            .value())
         .createWorldDimensions()
         .dimensions();

      LevelStem stamm = switch (dimension) {
         case "nether" -> (LevelStem)dimensionen.get(LevelStem.NETHER);
         case "end" -> (LevelStem)dimensionen.get(LevelStem.END);
         default -> (LevelStem)dimensionen.get(LevelStem.OVERWORLD);
      };
      List<Holder<Biome>> biome = stamm.generator().getBiomeSource().possibleBiomes().stream().toList();
      List<StepFeatureData> nummerierung = FeatureSorter.buildFeaturesPerStep(
         biome, eintragx -> ((Biome)eintragx.value()).getGenerationSettings().features(), true
      );
      Map<PlacedFeature, Erz> merkmalZuErz = new HashMap<>();
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_COAL_LOWER, 6, Erz.Art.KOHLE);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_COAL_UPPER, 6, Erz.Art.KOHLE);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_IRON_MIDDLE, 6, Erz.Art.EISEN);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_IRON_SMALL, 6, Erz.Art.EISEN);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_IRON_UPPER, 6, Erz.Art.EISEN);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_GOLD, 6, Erz.Art.GOLD);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_GOLD_LOWER, 6, Erz.Art.GOLD);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_GOLD_EXTRA, 6, Erz.Art.GOLD);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_REDSTONE, 6, Erz.Art.REDSTONE);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_REDSTONE_LOWER, 6, Erz.Art.REDSTONE);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_DIAMOND, 6, Erz.Art.DIAMANT);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_DIAMOND_BURIED, 6, Erz.Art.DIAMANT);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_DIAMOND_LARGE, 6, Erz.Art.DIAMANT);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_DIAMOND_MEDIUM, 6, Erz.Art.DIAMANT);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_LAPIS, 6, Erz.Art.LAPIS);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_LAPIS_BURIED, 6, Erz.Art.LAPIS);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_COPPER, 6, Erz.Art.KUPFER);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_COPPER_LARGE, 6, Erz.Art.KUPFER);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_EMERALD, 6, Erz.Art.SMARAGD);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_GOLD_NETHER, 7, Erz.Art.GOLD);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_GOLD_DELTAS, 7, Erz.Art.GOLD);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_QUARTZ_NETHER, 7, Erz.Art.QUARZ);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_QUARTZ_DELTAS, 7, Erz.Art.QUARZ);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_ANCIENT_DEBRIS_SMALL, 7, Erz.Art.NETHERIT);
      eintragen(merkmalZuErz, nummerierung, merkmale, OrePlacements.ORE_ANCIENT_DEBRIS_LARGE, 7, Erz.Art.NETHERIT);
      Map<ResourceKey<Biome>, List<Erz>> proBiom = new LinkedHashMap<>();

      for (Holder<Biome> eintrag : biome) {
         List<Erz> liste = new ArrayList<>();
         ((Biome)eintrag.value())
            .getGenerationSettings()
            .features()
            .stream()
            .flatMap(HolderSet::stream)
            .<PlacedFeature>map(Holder::value)
            .filter(merkmalZuErz::containsKey)
            .forEach(merkmal -> liste.add(merkmalZuErz.get(merkmal)));
         proBiom.put((ResourceKey<Biome>)eintrag.unwrapKey().orElseThrow(), liste);
      }

      return proBiom;
   }

   private static String name(ResourceKey<PlacedFeature> schluessel) {
      String text = schluessel.toString();
      int doppelpunkt = text.lastIndexOf(58);
      return text.substring(doppelpunkt + 1).replace("]", "").trim();
   }

   private static void eintragen(
      Map<PlacedFeature, Erz> ziel,
      List<StepFeatureData> nummerierung,
      RegistryLookup<PlacedFeature> merkmale,
      ResourceKey<PlacedFeature> schluessel,
      int schritt,
      Erz.Art art
   ) {
      try {
         PlacedFeature merkmal = (PlacedFeature)merkmale.getOrThrow(schluessel).value();
         int stelle = nummerierung.get(schritt).indexMapping().applyAsInt(merkmal);
         ziel.put(merkmal, new Erz(merkmal, name(schluessel), schritt, stelle, art));
      } catch (RuntimeException var8) {
         GlowCubeClient.LOGGER.warn("OreSim: {} nicht im Verzeichnis ({})", schluessel, var8.toString());
      }
   }

   public static enum Art {
      KOHLE("Kohle", -13685706),
      EISEN("Eisen", -1266313),
      GOLD("Gold", -531170),
      REDSTONE("Redstone", -719081),
      DIAMANT("Diamant", -14551809),
      LAPIS("Lapis", -16246083),
      KUPFER("Kupfer", -1075456),
      SMARAGD("Smaragd", -14954195),
      QUARZ("Quarz", -3289651),
      NETHERIT("Netherit", -3073035);

      private final String bezeichnung;
      private final int farbe;

      private Art(String bezeichnung, int farbe) {
         this.bezeichnung = bezeichnung;
         this.farbe = farbe;
      }

      public String bezeichnung() {
         return this.bezeichnung;
      }

      public int farbe() {
         return this.farbe;
      }
   }
}
