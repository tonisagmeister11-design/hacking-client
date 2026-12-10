package net.glowcube.client.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({MultiPlayerGameMode.class})
public interface MultiPlayerGameModeAccessor {
   @Invoker("ensureHasSentCarriedItem")
   void glowcube$auswahlMelden();

   @Invoker("startPrediction")
   void glowcube$vorhersagen(ClientLevel var1, PredictiveAction var2);
}
