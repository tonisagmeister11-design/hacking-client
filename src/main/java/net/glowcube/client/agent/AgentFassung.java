package net.glowcube.client.agent;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ChunkPos;

final class AgentFassung {
   private AgentFassung() {
   }

   static Mannequin mannequin(ServerLevel welt) {
      for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
         if (BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath().equals("mannequin")) {
            return t.create(welt, EntitySpawnReason.COMMAND) instanceof Mannequin m ? m : null;
         }
      }

      return null;
   }

   static void unverwundbar(Entity wer) {
      wer.setPermanentlyInvulnerable(true);
   }

   static void schwingen(LivingEntity wer) {
      wer.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
   }

   static long chunk(BlockPos pos, int dx, int dz) {
      ChunkPos c = ChunkPos.containing(pos);
      return ChunkPos.pack(c.x() + dx, c.z() + dz);
   }

   static void rueckstoss(LivingEntity ziel, LivingEntity von, ServerLevel welt, double dx, double dz) {
      ziel.knockback(0.5, dx, dz, welt.damageSources().mobAttack(von), 1.0F);
   }

   static void kanaeleRegistrieren() {
      PayloadTypeRegistry.serverboundPlay().register(AgentPaket.TYP, AgentPaket.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(AgentPaket.TYP, AgentPaket.CODEC);
   }
}
