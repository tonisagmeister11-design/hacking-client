package net.glowcube.client.module.render;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;

public final class Freecam extends Module {
   private static Freecam instanz;
   private final NumberSetting tempo = this.register(new NumberSetting("Tempo", "Bloecke je Tick (Sprinttaste verdoppelt)", 1.0, 0.1, 5.0, 0.1));
   private final BooleanSetting sperren = this.register(
      new BooleanSetting("Interaktion sperren", "Solange Freecam laeuft nichts abbauen, anklicken oder schlagen", true)
   );
   private RemotePlayer kamera;
   private ClientInput vorherEingabe;
   private float gier;
   private float neigung;

   public Freecam() {
      super("Freecam", "Kamera fliegt frei, der Koerper bleibt stehen", Category.RENDER);
      instanz = this;
   }

   @Override
   public void onEnable() {
      if (this.inGame()) {
         this.kamera = new RemotePlayer(this.level(), new GameProfile(UUID.randomUUID(), "Freecam"));
         this.gier = this.player().getYRot();
         this.neigung = this.player().getXRot();
         this.kamera.setPos(this.player().getX(), this.player().getY(), this.player().getZ());
         this.kamera.xo = this.kamera.getX();
         this.kamera.yo = this.kamera.getY();
         this.kamera.zo = this.kamera.getZ();
         this.blickSetzen();
         this.kamera.noPhysics = true;
         this.vorherEingabe = this.player().input;
         this.player().input = new ClientInput();
         mc.setCameraEntity(this.kamera);
      }
   }

   @Override
   public void onDisable() {
      if (mc.player != null) {
         if (this.kamera != null) {
            mc.setCameraEntity(mc.player);
         }

         if (this.vorherEingabe != null) {
            mc.player.input = this.vorherEingabe;
         }
      }

      this.kamera = null;
      this.vorherEingabe = null;
   }

   @Override
   public void onTick() {
      if (this.kamera == null || this.kamera.level() != this.level()) {
         this.onDisable();
         this.onEnable();
         if (this.kamera == null) {
            return;
         }
      }

      if (mc.getCameraEntity() != this.kamera) {
         mc.setCameraEntity(this.kamera);
      }

      this.kamera.xo = this.kamera.getX();
      this.kamera.yo = this.kamera.getY();
      this.kamera.zo = this.kamera.getZ();
      double v = this.tempo.get() * (mc.options.keySprint.isDown() ? 2.0 : 1.0);
      double rad = Math.toRadians(this.gier);
      double vx = -Math.sin(rad);
      double vz = Math.cos(rad);
      double rx = -vz;
      double dx = 0.0;
      double dy = 0.0;
      double dz = 0.0;
      if (mc.options.keyUp.isDown()) {
         dx += vx;
         dz += vz;
      }

      if (mc.options.keyDown.isDown()) {
         dx -= vx;
         dz -= vz;
      }

      if (mc.options.keyRight.isDown()) {
         dx += rx;
         dz += vx;
      }

      if (mc.options.keyLeft.isDown()) {
         dx -= rx;
         dz -= vx;
      }

      if (mc.options.keyJump.isDown()) {
         dy++;
      }

      if (mc.options.keyShift.isDown()) {
         dy--;
      }

      double laenge = Math.sqrt(dx * dx + dz * dz);
      if (laenge > 1.0) {
         dx /= laenge;
         dz /= laenge;
      }

      this.kamera.setPos(this.kamera.getX() + dx * v, this.kamera.getY() + dy * v, this.kamera.getZ() + dz * v);
      this.blickSetzen();
   }

   private void blickSetzen() {
      this.kamera.setYRot(this.gier);
      this.kamera.setXRot(this.neigung);
      this.kamera.yRotO = this.gier;
      this.kamera.xRotO = this.neigung;
      this.kamera.setYHeadRot(this.gier);
   }

   public static boolean aktiv() {
      return instanz != null && instanz.isEnabled() && instanz.kamera != null;
   }

   public static void drehen(double dy, double dx) {
      Freecam f = instanz;
      f.gier += (float)dy * 0.15F;
      f.neigung = Math.max(-90.0F, Math.min(90.0F, f.neigung + (float)dx * 0.15F));
      if (f.kamera != null) {
         f.blickSetzen();
      }
   }

   public static Entity kamera() {
      return instanz == null ? null : instanz.kamera;
   }

   @Override
   public boolean onBlockBreak(BlockPos pos) {
      return this.sperren.get();
   }

   @Override
   public boolean onBlockUse(BlockHitResult treffer, InteractionHand hand) {
      return this.sperren.get();
   }

   @Override
   public boolean onEntityAttack(Entity ziel) {
      return this.sperren.get();
   }

   @Override
   public boolean onEntityUse(Entity ziel, InteractionHand hand) {
      return this.sperren.get();
   }

   @Override
   public boolean bleibtNachWeltwechsel() {
      return false;
   }
}
