package net.glowcube.client.util;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

public final class Navigation {
   private static final double ANKUNFT = 2.25;
   private static List<BlockPos> pfad;
   private static int pfadIndex;
   private static BlockPos pfadZiel;
   private static int neuRechnen;
   private static BlockPos letztePos;
   private static int stehtFest;

   private Navigation() {
   }

   private static Minecraft mc() {
      return Minecraft.getInstance();
   }

   public static void stopp() {
      mc().options.keyUp.setDown(false);
      mc().options.keyJump.setDown(false);
   }

   public static boolean laufeZu(BlockPos ziel) {
      LocalPlayer spieler = mc().player;
      if (spieler != null && mc().level != null) {
         double dx = ziel.getX() + 0.5 - spieler.getX();
         double dz = ziel.getZ() + 0.5 - spieler.getZ();
         if (dx * dx + dz * dz <= 2.25 && Math.abs(ziel.getY() - spieler.getY()) <= 1.5) {
            stopp();
            pfad = null;
            return true;
         } else {
            if (neuRechnen > 0) {
               neuRechnen--;
            }

            steckenPruefen(spieler.blockPosition());
            boolean zielNeu = pfadZiel == null || !pfadZiel.equals(ziel);
            boolean fertig = pfad != null && pfadIndex >= pfad.size();
            if ((pfad == null || zielNeu || fertig) && (zielNeu || neuRechnen <= 0)) {
               pfad = PfadFinder.finde(spieler.blockPosition(), ziel);
               pfadIndex = 0;
               pfadZiel = ziel;
               neuRechnen = 40;
            }

            if (pfad != null && !pfad.isEmpty()) {
               if (pfadIndex >= pfad.size()) {
                  pfadIndex = pfad.size() - 1;
               }

               BlockPos wegpunkt = pfad.get(pfadIndex);
               boolean erreicht = laufe(Vec3.atCenterOf(wegpunkt));
               if (erreicht && pfadIndex < pfad.size() - 1) {
                  pfadIndex++;
               }

               return false;
            } else {
               return laufe(Vec3.atCenterOf(ziel));
            }
         }
      } else {
         return false;
      }
   }

   private static void steckenPruefen(BlockPos jetzt) {
      if (letztePos != null && letztePos.equals(jetzt)) {
         stehtFest++;
         if (stehtFest > 25) {
            neuRechnen = 0;
            mc().options.keyJump.setDown(true);
            stehtFest = 0;
         }
      } else {
         stehtFest = 0;
      }

      letztePos = jetzt;
   }

   public static boolean laufe(Vec3 ziel) {
      LocalPlayer spieler = mc().player;
      if (spieler == null) {
         return false;
      } else {
         double dx = ziel.x - spieler.getX();
         double dz = ziel.z - spieler.getZ();
         double waagrechtQuadrat = dx * dx + dz * dz;
         if (waagrechtQuadrat <= 2.25) {
            stopp();
            return true;
         } else {
            float gier = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
            spieler.setYRot(gier);
            double laenge = Math.sqrt(waagrechtQuadrat);
            double nx = dx / laenge;
            double nz = dz / laenge;
            BlockPos fuss = spieler.blockPosition();
            BlockPos vorFuss = BlockPos.containing(spieler.getX() + nx * 0.6, spieler.getY(), spieler.getZ() + nz * 0.6);
            BlockPos vorKopf = vorFuss.above();
            BlockPos unterVorFuss = vorFuss.below();
            if (!fluessig(vorFuss) && !fluessig(unterVorFuss)) {
               boolean wandUnten = !frei(vorFuss);
               boolean wandOben = !frei(vorKopf);
               boolean lueckeVoraus = frei(vorFuss) && frei(unterVorFuss) && frei(unterVorFuss.below());
               mc().options.keyUp.setDown(true);
               mc().options.keyJump.setDown(false);
               if (wandUnten && wandOben) {
                  mc().options.keyUp.setDown(false);
                  turmSchritt();
                  return false;
               } else if (wandUnten) {
                  mc().options.keyJump.setDown(true);
                  return false;
               } else if (lueckeVoraus) {
                  mc().options.keyUp.setDown(false);
                  bruecke(unterVorFuss);
                  return false;
               } else {
                  return false;
               }
            } else {
               stopp();
               return false;
            }
         }
      }
   }

   private static boolean frei(BlockPos pos) {
      return mc().level.getBlockState(pos).getCollisionShape(mc().level, pos).isEmpty();
   }

   private static boolean fluessig(BlockPos pos) {
      return !mc().level.getBlockState(pos).getFluidState().isEmpty();
   }

   private static void turmSchritt() {
      LocalPlayer spieler = mc().player;
      mc().options.keyJump.setDown(true);
      if (!spieler.onGround() && spieler.getDeltaMovement().y > 0.0 && spieler.getDeltaMovement().y < 0.15) {
         BlockPos unten = spieler.blockPosition().below();
         if (frei(unten)) {
            setze(unten);
         }
      }
   }

   private static void bruecke(BlockPos luecke) {
      if (frei(luecke)) {
         setze(luecke);
      }
   }

   private static void setze(BlockPos pos) {
      FindItemResult fund = InvUtils.findeInHotbar(Navigation::istBauklotz);
      if (fund.found()) {
         BlockUtils.setzen(pos, fund, true, 40, true, true);
      }
   }

   private static boolean istBauklotz(ItemStack stack) {
      if (!(stack.getItem() instanceof BlockItem blockItem)) {
         return false;
      } else {
         Block var4 = blockItem.getBlock();
         String id = BuiltInRegistries.BLOCK.getKey(var4).getPath();
         return id.equals("cobblestone")
            || id.equals("dirt")
            || id.equals("stone")
            || id.equals("cobbled_deepslate")
            || id.equals("netherrack")
            || id.endsWith("_planks");
      }
   }
}
