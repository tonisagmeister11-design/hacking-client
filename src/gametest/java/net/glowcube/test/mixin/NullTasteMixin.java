package net.glowcube.test.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nur Testlauf: Fabric-Gametest setzt Optionen zurueck, fremde Mods haben dort teils keine Standardtaste. */
@Mixin(InputConstants.class)
public class NullTasteMixin {
    @Inject(method = "getKey(Ljava/lang/String;)Lcom/mojang/blaze3d/platform/InputConstants$Key;", at = @At("HEAD"), cancellable = true)
    private static void glowcubeTest$nullTaste(String name, CallbackInfoReturnable<InputConstants.Key> cir) {
        if (name == null) {
            System.out.println("[Selbsttest] Taste ohne Standardwert abgefangen");
            cir.setReturnValue(InputConstants.UNKNOWN);
        }
    }
}
