package net.glowcube.client.agent;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;

final class AgentBloecke {
   static final double NIE = Double.POSITIVE_INFINITY;
   static final ItemStack SPITZHACKE = new ItemStack(Items.DIAMOND_PICKAXE);
   static final ItemStack AXT = new ItemStack(Items.DIAMOND_AXE);
   static final ItemStack SCHAUFEL = new ItemStack(Items.DIAMOND_SHOVEL);
   static final ItemStack HACKE = new ItemStack(Items.DIAMOND_HOE);
   static final ItemStack SCHERE = new ItemStack(Items.SHEARS);

   private AgentBloecke() {
   }

   static boolean istZiel(BlockState s, Auftrag auftrag, String art) {
      return switch (auftrag) {
         case HOLZ -> s.is(BlockTags.LOGS);
         case STEIN -> s.is(BlockTags.BASE_STONE_OVERWORLD) && !s.is(Blocks.GRAVEL) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.COBBLED_DEEPSLATE);
         case ERZ -> istErz(s, art);
         case TUNNEL -> istErz(s, "Alle");
         case BAUER -> reif(s);
         case WAECHTER, BAUMEISTER, JAEGER -> false;
      };
   }

   static boolean reif(BlockState s) {
      return s.getBlock() instanceof CropBlock pflanze ? pflanze.isMaxAge(s) : s.is(Blocks.NETHER_WART) && (Integer)s.getValue(NetherWartBlock.AGE) >= 3;
   }

   private static boolean istErz(BlockState s, String art) {
      return switch (art) {
         case "Diamant" -> s.is(Blocks.DIAMOND_ORE) || s.is(Blocks.DEEPSLATE_DIAMOND_ORE);
         case "Eisen" -> s.is(BlockTags.IRON_ORES);
         case "Gold" -> s.is(BlockTags.GOLD_ORES);
         case "Redstone" -> s.is(Blocks.REDSTONE_ORE) || s.is(Blocks.DEEPSLATE_REDSTONE_ORE);
         case "Lapis" -> s.is(Blocks.LAPIS_ORE) || s.is(Blocks.DEEPSLATE_LAPIS_ORE);
         case "Kohle" -> s.is(Blocks.COAL_ORE) || s.is(Blocks.DEEPSLATE_COAL_ORE);
         case "Kupfer" -> s.is(BlockTags.COPPER_ORES);
         case "Smaragd" -> s.is(Blocks.EMERALD_ORE) || s.is(Blocks.DEEPSLATE_EMERALD_ORE);
         case "Antiker Schrott" -> s.is(Blocks.ANCIENT_DEBRIS);
         case "Quarz" -> s.is(Blocks.NETHER_QUARTZ_ORE);
         default -> s.is(Blocks.DIAMOND_ORE)
            || s.is(Blocks.DEEPSLATE_DIAMOND_ORE)
            || s.is(BlockTags.IRON_ORES)
            || s.is(BlockTags.GOLD_ORES)
            || s.is(Blocks.REDSTONE_ORE)
            || s.is(Blocks.DEEPSLATE_REDSTONE_ORE)
            || s.is(Blocks.LAPIS_ORE)
            || s.is(Blocks.DEEPSLATE_LAPIS_ORE)
            || s.is(Blocks.COAL_ORE)
            || s.is(Blocks.DEEPSLATE_COAL_ORE)
            || s.is(BlockTags.COPPER_ORES)
            || s.is(Blocks.EMERALD_ORE)
            || s.is(Blocks.DEEPSLATE_EMERALD_ORE)
            || s.is(Blocks.ANCIENT_DEBRIS)
            || s.is(Blocks.NETHER_QUARTZ_ORE);
      };
   }

   static int besteHoehe(Auftrag auftrag, String art, Level welt) {
      if (auftrag != Auftrag.ERZ) {
         return Integer.MIN_VALUE;
      } else {
         boolean nether = welt.dimension() == Level.NETHER;

         return switch (art) {
            case "Diamant", "Redstone" -> -58;
            case "Eisen" -> 16;
            case "Gold" -> nether ? 30 : -16;
            case "Lapis" -> 0;
            case "Kohle" -> 96;
            case "Kupfer" -> 48;
            case "Smaragd" -> 120;
            case "Antiker Schrott" -> 15;
            case "Quarz" -> 60;
            default -> nether ? 15 : -54;
         };
      }
   }

   static boolean geladen(ServerLevel welt, BlockPos p) {
      return welt.isLoaded(p);
   }

   static boolean frei(ServerLevel welt, BlockPos p, BlockState s) {
      return !s.getFluidState().is(FluidTags.LAVA)
            && !s.is(BlockTags.FIRE)
            && !s.is(Blocks.POWDER_SNOW)
            && !s.is(Blocks.SWEET_BERRY_BUSH)
            && !s.is(Blocks.COBWEB)
         ? s.getCollisionShape(welt, p).isEmpty()
         : false;
   }

   static boolean traegt(ServerLevel welt, BlockPos p, BlockState s) {
      return !s.getCollisionShape(welt, p).isEmpty()
         && !s.getFluidState().is(FluidTags.LAVA)
         && !s.is(Blocks.MAGMA_BLOCK)
         && !s.is(Blocks.CAMPFIRE)
         && !s.is(Blocks.SOUL_CAMPFIRE);
   }

   static boolean abbaubar(ServerLevel welt, BlockPos p, BlockState s) {
      if (!s.isAir() && s.getFluidState().isEmpty() && !s.hasBlockEntity()) {
         float haerte = s.getDestroySpeed(welt, p);
         if (!(haerte < 0.0F) && !(haerte > 30.0F)) {
            for (Direction d : Direction.values()) {
               BlockPos n = p.relative(d);
               if (geladen(welt, n) && welt.getBlockState(n).getFluidState().is(FluidTags.LAVA)) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   static ItemStack werkzeug(BlockState s) {
      ItemStack bestes = SPITZHACKE;
      float tempo = SPITZHACKE.getDestroySpeed(s);

      for (ItemStack w : new ItemStack[]{AXT, SCHAUFEL, HACKE, SCHERE}) {
         float t = w.getDestroySpeed(s);
         if (t > tempo) {
            tempo = t;
            bestes = w;
         }
      }

      return bestes;
   }

   static int abbauTicks(ServerLevel welt, BlockPos p, BlockState s) {
      float haerte = s.getDestroySpeed(welt, p);
      if (haerte <= 0.0F) {
         return 1;
      } else {
         ItemStack w = werkzeug(s);
         float tempo = w.getDestroySpeed(s);
         boolean passend = !s.requiresCorrectToolForDrops() || w.isCorrectToolForDrops(s);
         return Math.max(1, (int)Math.ceil(haerte * (passend ? 30.0F : 100.0F) / Math.max(1.0F, tempo)));
      }
   }

   static boolean istBaustein(ItemStack s) {
      return s.is(Items.COBBLESTONE)
         || s.is(Items.COBBLED_DEEPSLATE)
         || s.is(Items.DIRT)
         || s.is(Items.NETHERRACK)
         || s.is(Items.STONE)
         || s.is(Items.DEEPSLATE)
         || s.is(Items.ANDESITE)
         || s.is(Items.DIORITE)
         || s.is(Items.GRANITE)
         || s.is(Items.TUFF)
         || s.is(Items.BLACKSTONE)
         || s.is(Items.BASALT);
   }
}
