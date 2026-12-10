package net.glowcube.client.module.render;

import java.util.ArrayList;
import java.util.List;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.mixin.BlockBehaviourAccessor;
import net.glowcube.client.render.WeltRender;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public final class HoleEsp extends Module {
   private final NumberSetting waagrecht = this.register(new NumberSetting("Umkreis", "Wie weit zur Seite gesucht wird", 8.0, 2.0, 24.0, 1.0));
   private final NumberSetting senkrecht = this.register(new NumberSetting("Hoehe der Suche", "Wie weit nach oben und unten gesucht wird", 3.0, 1.0, 12.0, 1.0));
   private final NumberSetting lochHoehe = this.register(
      new NumberSetting("Lochhoehe", "Wie viele Felder ueber dem Loch frei sein muessen", 2.0, 1.0, 3.0, 1.0)
   );
   private final BooleanSetting doppelte = this.register(new BooleanSetting("Doppelloecher", "Auch Loecher aus zwei Feldern zeigen", true));
   private final BooleanSetting spinnweben = this.register(new BooleanSetting("Spinnweben zulassen", "Spinnweben nicht als Hindernis zaehlen", false));
   private final BooleanSetting eigenesAus = this.register(new BooleanSetting("Eigenes auslassen", "Das Feld, in dem man selbst steht, nicht zeigen", true));
   private final NumberSetting kastenHoehe = this.register(new NumberSetting("Kastenhoehe", "Wie hoch der gezeichnete Kasten ist", 1.0, 0.1, 2.0, 0.1));
   private static final int FARBE_BEDROCK = -12848940;
   private static final int FARBE_OBSIDIAN = -6591489;
   private static final int FARBE_GEMISCHT = -15043;
   private volatile List<HoleEsp.Loch> loecher = List.of();

   public HoleEsp() {
      super("HoleESP", "Zeigt Loecher, die Explosionen standhalten", Category.RENDER);
   }

   @Override
   public void onTick() {
      List<HoleEsp.Loch> gefunden = new ArrayList<>();
      BlockPos mitte = this.player().blockPosition();
      int w = this.waagrecht.getInt();
      int h = this.senkrecht.getInt();
      MutableBlockPos probe = new MutableBlockPos();

      for (int dx = -w; dx <= w; dx++) {
         for (int dy = -h; dy <= h; dy++) {
            for (int dz = -w; dz <= w; dz++) {
               probe.set(mitte.getX() + dx, mitte.getY() + dy, mitte.getZ() + dz);
               HoleEsp.Loch loch = this.pruefen(probe.immutable());
               if (loch != null) {
                  gefunden.add(loch);
               }
            }
         }
      }

      this.loecher = gefunden;
   }

   private HoleEsp.Loch pruefen(BlockPos pos) {
      if (!this.brauchbar(pos)) {
         return null;
      } else {
         int bedrock = 0;
         int obsidian = 0;
         Direction offen = null;

         for (Direction seite : Direction.values()) {
            if (seite != Direction.UP) {
               BlockPos nachbar = pos.relative(seite);
               Block block = this.level().getBlockState(nachbar).getBlock();
               boolean abbaubar = block.defaultDestroyTime() >= 0.0F;
               if (hatKollision(block) && !abbaubar) {
                  bedrock++;
               } else if (block.getExplosionResistance() >= 600.0F && abbaubar) {
                  obsidian++;
               } else {
                  if (seite == Direction.DOWN) {
                     return null;
                  }

                  if (!this.doppelte.get() || offen != null || !this.brauchbar(nachbar)) {
                     return null;
                  }

                  for (Direction weiter : Direction.values()) {
                     if (weiter != seite.getOpposite() && weiter != Direction.UP) {
                        Block dahinter = this.level().getBlockState(nachbar.relative(weiter)).getBlock();
                        boolean weich = dahinter.defaultDestroyTime() >= 0.0F;
                        if (hatKollision(dahinter) && !weich) {
                           bedrock++;
                        } else {
                           if (!(dahinter.getExplosionResistance() >= 600.0F) || !weich) {
                              return null;
                           }

                           obsidian++;
                        }
                     }
                  }

                  offen = seite;
               }
            }
         }

         if (obsidian + bedrock == 5 && offen == null) {
            return new HoleEsp.Loch(pos, farbe(obsidian, bedrock, 5));
         } else {
            return obsidian + bedrock == 8 && this.doppelte.get() && offen != null ? new HoleEsp.Loch(pos, farbe(obsidian, bedrock, 8)) : null;
         }
      }
   }

   private static int farbe(int obsidian, int bedrock, int voll) {
      if (obsidian == voll) {
         return -6591489;
      } else {
         return bedrock == voll ? -12848940 : -15043;
      }
   }

   private boolean brauchbar(BlockPos pos) {
      if (this.eigenesAus.get() && this.player().blockPosition().equals(pos)) {
         return false;
      } else {
         Block block = this.level().getBlockState(pos).getBlock();
         if (!this.spinnweben.get() && block == Blocks.COBWEB) {
            return false;
         } else if (hatKollision(block)) {
            return false;
         } else {
            for (int i = 0; i < this.lochHoehe.getInt(); i++) {
               if (hatKollision(this.level().getBlockState(pos.above(i)).getBlock())) {
                  return false;
               }
            }

            return true;
         }
      }
   }

   private static boolean hatKollision(Block block) {
      return ((BlockBehaviourAccessor)block).glowcube$hatKollision();
   }

   @Override
   public void onWorldRender(WeltRender render) {
      for (HoleEsp.Loch loch : this.loecher) {
         BlockPos p = loch.pos();
         render.box(new AABB(p.getX(), p.getY(), p.getZ(), p.getX() + 1.0, p.getY() + this.kastenHoehe.get(), p.getZ() + 1.0), loch.farbe(), true);
      }
   }

   @Override
   public void onDisable() {
      this.loecher = List.of();
   }

   @Override
   public String hudSuffix() {
      return this.loecher.isEmpty() ? null : String.valueOf(this.loecher.size());
   }

   private record Loch(BlockPos pos, int farbe) {
   }
}
