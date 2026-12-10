package net.glowcube.client.module.render;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BlockListSetting;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.Gamma;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

public final class XRay extends Module {
   private static XRay instance;
   private final BlockListSetting blocks = this.register(
      new BlockListSetting(
         "Blocks",
         "Was sichtbar bleibt",
         "minecraft:diamond_ore",
         "minecraft:deepslate_diamond_ore",
         "minecraft:ancient_debris",
         "minecraft:emerald_ore",
         "minecraft:deepslate_emerald_ore",
         "minecraft:gold_ore",
         "minecraft:deepslate_gold_ore",
         "minecraft:iron_ore",
         "minecraft:deepslate_iron_ore",
         "minecraft:copper_ore",
         "minecraft:deepslate_copper_ore",
         "minecraft:redstone_ore",
         "minecraft:deepslate_redstone_ore",
         "minecraft:lapis_ore",
         "minecraft:deepslate_lapis_ore",
         "minecraft:coal_ore",
         "minecraft:deepslate_coal_ore",
         "minecraft:nether_gold_ore",
         "minecraft:nether_quartz_ore",
         "minecraft:chest",
         "minecraft:trapped_chest",
         "minecraft:barrel",
         "minecraft:spawner",
         "minecraft:trial_spawner",
         "minecraft:vault",
         "minecraft:budding_amethyst",
         "minecraft:raw_iron_block",
         "minecraft:water",
         "minecraft:lava",
         "minecraft:portal",
         "minecraft:end_portal_frame"
      )
   );
   private final BooleanSetting brighten = this.register(new BooleanSetting("Brighten", "Helligkeit hochziehen, damit die Adern im Dunkeln stehen", true));

   public XRay() {
      super("X-Ray", "Laesst nur ausgewaehlte Bloecke stehen", Category.RENDER, 27);
      instance = this;
   }

   @Override
   public void onEnable() {
      if (this.brighten.get()) {
         Gamma.acquire();
      }

      this.reloadChunks();
   }

   @Override
   public void onDisable() {
      if (this.brighten.get()) {
         Gamma.release();
      }

      this.reloadChunks();
   }

   private void reloadChunks() {
      Netz.chunksNeuZeichnen();
   }

   public BlockListSetting blocks() {
      return this.blocks;
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }

   public static boolean visible(BlockState state) {
      return instance == null ? true : instance.blocks.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
   }
}
