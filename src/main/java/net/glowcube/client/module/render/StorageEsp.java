package net.glowcube.client.module.render;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.render.Netz;
import net.glowcube.client.render.WeltRender;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

public final class StorageEsp extends Module {
   private static final int CHEST = -15043;
   private static final int ENDER = -6591489;
   private static final int SHULKER = -41054;
   private static final int HOPPER = -6642760;
   private final NumberSetting range = this.register(new NumberSetting("Range", "Umkreis in Chunks", 6.0, 1.0, 16.0, 1.0));
   private final BooleanSetting chests = this.register(new BooleanSetting("Chests", "Kisten und Faesser", true));
   private final BooleanSetting enderChests = this.register(new BooleanSetting("Ender", "Enderkisten", true));
   private final BooleanSetting shulkers = this.register(new BooleanSetting("Shulker", "Shulkerkisten", true));
   private final BooleanSetting hoppers = this.register(new BooleanSetting("Hopper", "Trichter, Werfer, Spender", false));

   public StorageEsp() {
      super("StorageESP", "Behaelter durch Waende", Category.RENDER);
   }

   @Override
   public void onWorldRender(WeltRender render) {
      if (this.inGame()) {
         int radius = this.range.getInt();
         int centerX = Netz.chunkX(this.player().chunkPosition());
         int centerZ = Netz.chunkZ(this.player().chunkPosition());

         for (int x = centerX - radius; x <= centerX + radius; x++) {
            for (int z = centerZ - radius; z <= centerZ + radius; z++) {
               LevelChunk chunk = this.level().getChunkSource().getChunk(x, z, false);
               if (chunk != null) {
                  for (BlockEntity entity : chunk.getBlockEntities().values()) {
                     int color = this.colorFor(entity);
                     if (color != 0) {
                        render.box(this.boxFor(entity.getBlockPos()), color, true);
                     }
                  }
               }
            }
         }
      }
   }

   private int colorFor(BlockEntity entity) {
      if (entity instanceof EnderChestBlockEntity) {
         return this.enderChests.get() ? -6591489 : 0;
      } else if (entity instanceof ShulkerBoxBlockEntity) {
         return this.shulkers.get() ? -41054 : 0;
      } else if (entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity) {
         return this.chests.get() ? -15043 : 0;
      } else if (!(entity instanceof HopperBlockEntity) && !(entity instanceof DispenserBlockEntity)) {
         return 0;
      } else {
         return this.hoppers.get() ? -6642760 : 0;
      }
   }

   private AABB boxFor(BlockPos pos) {
      return new AABB(pos).deflate(0.02);
   }
}
