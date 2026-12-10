package net.glowcube.client.mixin;

import java.util.Map;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({LivingEntity.class})
public interface LivingEntityAccessor {
   @Invoker("jumpFromGround")
   void glowcube$springen();

   @Accessor("activeEffects")
   Map<?, MobEffectInstance> glowcube$wirkungen();
}
