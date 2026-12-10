package net.glowcube.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({Minecraft.class})
public interface MinecraftAccessor {
   @Accessor("fps")
   static int glowcube$fps() {
      throw new AssertionError();
   }

   @Accessor("rightClickDelay")
   int glowcube$rechtsklickPause();

   @Accessor("rightClickDelay")
   void glowcube$setzeRechtsklickPause(int var1);
}
