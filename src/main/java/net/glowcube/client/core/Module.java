package net.glowcube.client.core;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.glowcube.client.core.setting.Setting;
import net.glowcube.client.render.WeltRender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;

public abstract class Module {
   protected static final Minecraft mc = Minecraft.getInstance();
   private final String name;
   private final String description;
   private final Category category;
   private final List<Setting> settings = new ArrayList<>();
   private boolean enabled;
   private int key;
   private float animation;

   protected Module(String name, String description, Category category) {
      this(name, description, category, InputConstants.UNKNOWN.getValue());
   }

   protected Module(String name, String description, Category category, int key) {
      this.name = name;
      this.description = description;
      this.category = category;
      this.key = key;
   }

   public void onEnable() {
   }

   public void onDisable() {
   }

   public void onTick() {
   }

   public void onWorldRender(WeltRender render) {
   }

   public boolean onPacketSend(Packet<?> packet) {
      return false;
   }

   public boolean onPacketReceive(Packet<?> packet) {
      return false;
   }

   public void onSendMovement() {
   }

   public boolean blockMovementPackets() {
      return false;
   }

   public boolean blockClientMove() {
      return false;
   }

   public boolean onBlockBreak(BlockPos pos) {
      return false;
   }

   public boolean onBlockUse(BlockHitResult treffer, InteractionHand hand) {
      return false;
   }

   public boolean onEntityAttack(Entity ziel) {
      return false;
   }

   public boolean onEntityUse(Entity ziel, InteractionHand hand) {
      return false;
   }

   public void toggle() {
      this.setEnabled(!this.enabled);
   }

   public void setEnabled(boolean value) {
      if (this.enabled != value) {
         this.enabled = value;
         if (value) {
            this.onEnable();
         } else {
            this.onDisable();
         }
      }
   }

   public void setEnabledSilently(boolean value) {
      this.enabled = value;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public String name() {
      return this.name;
   }

   public String description() {
      return this.description;
   }

   public Category category() {
      return this.category;
   }

   public int key() {
      return this.key;
   }

   public void setKey(int key) {
      this.key = key;
   }

   public boolean hasKey() {
      return this.key != InputConstants.UNKNOWN.getValue();
   }

   public String keyName() {
      return !this.hasKey() ? "--" : InputConstants.getKey(new KeyEvent(this.key, 0, 0, false)).getDisplayName().getString().toUpperCase(Locale.ROOT);
   }

   public boolean bleibtNachWeltwechsel() {
      return true;
   }

   public String hudSuffix() {
      return null;
   }

   public float animation() {
      return this.animation;
   }

   public void setAnimation(float animation) {
      this.animation = animation;
   }

   protected <T extends Setting> T register(T setting) {
      this.settings.add(setting);
      return setting;
   }

   public List<Setting> settings() {
      return this.settings;
   }

   protected LocalPlayer player() {
      return mc.player;
   }

   protected ClientLevel level() {
      return mc.level;
   }

   protected boolean inGame() {
      return mc.player != null && mc.level != null;
   }
}
