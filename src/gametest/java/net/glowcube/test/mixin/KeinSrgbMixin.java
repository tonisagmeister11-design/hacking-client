package net.glowcube.test.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Nur fuer den Testlauf: Xvfb bietet kein sRGB-faehiges GLX-Visual an. */
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlBackend")
public class KeinSrgbMixin {
    @Redirect(method = "createWindow", at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLVideo;SDL_GL_SetAttribute(II)Z"))
    private boolean glowcubeTest$attribut(int attr, int wert) {
        if (attr == 22) return true;
        return org.lwjgl.sdl.SDLVideo.SDL_GL_SetAttribute(attr, wert);
    }
}
