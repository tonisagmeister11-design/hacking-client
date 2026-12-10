package net.glowcube.client.module.world;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BlockListSetting;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.BlockUtils;
import net.glowcube.client.util.Rotations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class VeinMiner extends Module {
   private static final List<Vec3i> NACHBARN = new ArrayList<>();
   private final BlockListSetting bloecke = this.register(
      new BlockListSetting(
         "Bloecke",
         "Die Liste zur eingestellten Listenart",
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
         "deepslate_diamond_ore",
         "emerald_ore",
         "deepslate_emerald_ore",
         "nether_gold_ore",
         "nether_quartz_ore",
         "ancient_debris"
      )
   );
   private final ModeSetting listenArt = this.register(
      new ModeSetting("Listenart", "Weiss bricht nur die Liste, Schwarz alles ausser ihr", "Weissliste", "Weissliste", "Schwarzliste")
   );
   private final NumberSetting tiefe = this.register(new NumberSetting("Tiefe", "Wie viele Schritte weit die Ader verfolgt wird", 4.0, 1.0, 15.0, 1.0));
   private final NumberSetting pause = this.register(new NumberSetting("Pause", "Ticks zwischen zwei Bloecken", 0.0, 0.0, 20.0, 1.0));
   private final BooleanSetting drehen = this.register(new BooleanSetting("Drehen", "Dem Server die passende Blickrichtung melden", true));
   private final BooleanSetting schwingen = this.register(new BooleanSetting("Schwingen", "Die Hand sichtbar bewegen", true));
   private final List<BlockPos> ader = new ArrayList<>();
   private boolean angeschlagen;
   private int takt;

   public VeinMiner() {
      super("VeinMiner", "Baut die ganze Ader ab, wenn du ein Erz anschlaegst", Category.WORLD);
   }

   @Override
   public void onDisable() {
      this.ader.clear();
      this.takt = 0;
      this.angeschlagen = false;
   }

   @Override
   public boolean onBlockBreak(BlockPos pos) {
      if (!this.inGame()) {
         return false;
      } else {
         BlockState zustand = this.level().getBlockState(pos);
         if (zustand.getDestroySpeed(this.level(), pos) < 0.0F) {
            return false;
         } else if (!this.gesucht(zustand)) {
            return false;
         } else if (this.ader.stream().anyMatch(p -> p.equals(pos))) {
            return false;
         } else {
            Block ziel = zustand.getBlock();
            Set<BlockPos> gefunden = new LinkedHashSet<>();
            this.sammeln(ziel, pos, this.tiefe.getInt(), gefunden);
            gefunden.remove(pos);
            this.ader.addAll(gefunden);
            return false;
         }
      }
   }

   private void sammeln(Block ziel, BlockPos pos, int tiefe, Set<BlockPos> gefunden) {
      if (tiefe > 0 && !gefunden.contains(pos)) {
         gefunden.add(pos);
         if (!(this.player().getEyePosition().distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 36.0)) {
            for (Vec3i versatz : NACHBARN) {
               BlockPos nachbar = pos.offset(versatz);
               if (this.level().getBlockState(nachbar).getBlock() == ziel) {
                  this.sammeln(ziel, nachbar, tiefe - 1, gefunden);
               }
            }
         }
      }
   }

   @Override
   public void onTick() {
      this.ader.removeIf(posx -> this.level().getBlockState(posx).isAir());
      if (this.ader.isEmpty()) {
         this.takt = 0;
         this.angeschlagen = false;
      } else if (!this.angeschlagen && this.takt < this.pause.getInt()) {
         this.takt++;
      } else {
         this.takt = 0;
         BlockPos pos = this.ader.get(0);
         if (!this.angeschlagen) {
            Netz.schwingen(InteractionHand.MAIN_HAND);
            this.angeschlagen = true;
         }

         if (this.drehen.get()) {
            Rotations.rotate(Rotations.getYaw(pos), Rotations.getPitch(pos), 50, () -> BlockUtils.abbauen(pos, this.schwingen.get()));
         } else {
            BlockUtils.abbauen(pos, this.schwingen.get());
         }

         if (this.level().getBlockState(pos).isAir()) {
            this.ader.remove(0);
            this.angeschlagen = false;
         }
      }
   }

   private boolean gesucht(BlockState zustand) {
      String id = BuiltInRegistries.BLOCK.getKey(zustand.getBlock()).toString();
      boolean drauf = this.bloecke.contains(id);
      return this.listenArt.is("Weissliste") ? drauf : !drauf;
   }

   @Override
   public String hudSuffix() {
      return this.ader.isEmpty() ? null : String.valueOf(this.ader.size());
   }

   static {
      for (int x = -1; x <= 1; x++) {
         for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
               if (x != 0 || y != 0 || z != 0) {
                  NACHBARN.add(new Vec3i(x, y, z));
               }
            }
         }
      }
   }
}
