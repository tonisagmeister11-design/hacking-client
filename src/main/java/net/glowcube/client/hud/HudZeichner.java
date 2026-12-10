package net.glowcube.client.hud;

import net.minecraft.world.item.ItemStack;

public interface HudZeichner {
   void rect(float var1, float var2, float var3, float var4, int var5);

   void rundRect(float var1, float var2, float var3, float var4, float var5, int var6);

   void text(String var1, float var2, float var3, int var4, boolean var5);

   int breite(String var1);

   void gegenstand(ItemStack var1, int var2, int var3);
}
