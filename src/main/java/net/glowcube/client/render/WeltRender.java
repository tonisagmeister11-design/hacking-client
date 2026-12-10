package net.glowcube.client.render;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public interface WeltRender {
   void box(AABB var1, int var2, boolean var3);

   void tracer(Vec3 var1, int var2);

   void linie(Vec3 var1, Vec3 var2, int var3);
}
