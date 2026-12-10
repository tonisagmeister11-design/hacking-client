package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.world.phys.Vec3;

public final class PacketFly extends Module {
   private final ModeSetting modus = this.register(new ModeSetting("Modus", "Phase geht durch Bloecke, Paket bleibt an der Physik", "Phase", "Phase", "Paket"));
   private final NumberSetting waagrecht = this.register(new NumberSetting("Tempo", "Bloecke je Tick zur Seite", 0.5, 0.05, 2.0, 0.05));
   private final NumberSetting senkrecht = this.register(new NumberSetting("Steigen", "Bloecke je Tick nach oben und unten", 0.5, 0.05, 2.0, 0.05));
   private final NumberSetting fallen = this.register(
      new NumberSetting("Fallabstand", "Nach so vielen Ticks einmal nach unten melden (0 = nie)", 20.0, 0.0, 40.0, 1.0)
   );
   private final BooleanSetting schlucken = this.register(
      new BooleanSetting("Rubberband schlucken", "Korrekturen des Servers verwerfen, statt sich zurueckziehen zu lassen", true)
   );
   private Vec3 gemerkt;
   private int takt;

   public PacketFly() {
      super("PacketFly", "Fliegt ueber Pakete statt ueber die Physik", Category.EXPLOIT);
   }

   @Override
   public void onEnable() {
      if (this.inGame()) {
         this.gemerkt = this.player().position();
         this.takt = 0;
      }
   }

   @Override
   public boolean blockClientMove() {
      return this.modus.is("Phase");
   }

   @Override
   public boolean blockMovementPackets() {
      return true;
   }

   @Override
   public boolean onPacketReceive(Packet<?> packet) {
      return this.schlucken.get() && packet instanceof ClientboundPlayerPositionPacket;
   }

   @Override
   public boolean onPacketSend(Packet<?> packet) {
      if (packet instanceof Rot) {
         return true;
      } else if (packet instanceof PosRot voll) {
         this.player().connection.send(new Pos(voll.getX(0.0), voll.getY(0.0), voll.getZ(0.0), voll.isOnGround(), this.player().horizontalCollision));
         return true;
      } else {
         return false;
      }
   }

   @Override
   public void onTick() {
      if (this.player().isAlive()) {
         if (this.gemerkt == null) {
            this.gemerkt = this.player().position();
         }

         double hTempo = this.waagrecht.get();
         double vTempo = this.senkrecht.get();
         this.takt++;
         Vec3 vorwaerts = new Vec3(0.0, 0.0, hTempo).yRot(-((float)Math.toRadians(this.player().getYRot())));
         Vec3 richtung = Vec3.ZERO;
         if (mc.options.keyUp.isDown()) {
            richtung = richtung.add(vorwaerts);
         }

         if (mc.options.keyDown.isDown()) {
            richtung = richtung.add(vorwaerts.reverse());
         }

         if (mc.options.keyJump.isDown()) {
            richtung = richtung.add(0.0, vTempo, 0.0);
         }

         if (mc.options.keyShift.isDown()) {
            richtung = richtung.add(0.0, -vTempo, 0.0);
         }

         if (mc.options.keyLeft.isDown()) {
            richtung = richtung.add(vorwaerts.yRot((float)Math.toRadians(90.0)));
         }

         if (mc.options.keyRight.isDown()) {
            richtung = richtung.add(vorwaerts.yRot((float)(-Math.toRadians(90.0))));
         }

         boolean faellig = this.fallen.getInt() > 0 && this.takt > this.fallen.getInt();
         if (this.modus.is("Phase")) {
            if (faellig) {
               richtung = richtung.add(0.0, -vTempo, 0.0);
               this.takt = 0;
            }

            this.gemerkt = this.gemerkt.add(richtung);
            this.player().setDeltaMovement(Vec3.ZERO);
            this.player().setPos(this.gemerkt.x, this.gemerkt.y, this.gemerkt.z);
            this.player().connection.send(new Pos(this.gemerkt.x, this.gemerkt.y, this.gemerkt.z, false, false));
            this.player().connection.send(new Pos(this.gemerkt.x, this.gemerkt.y - 0.01, this.gemerkt.z, true, false));
         } else {
            if (faellig) {
               richtung = new Vec3(0.0, -vTempo, 0.0);
               this.takt = 0;
            }

            double x = this.player().getX() + richtung.x;
            double y = this.player().getY() + richtung.y;
            double z = this.player().getZ() + richtung.z;
            this.player().connection.send(new Pos(x, y, z, false, false));
            this.player().connection.send(new Pos(x, this.player().getY() - 420.69, z, true, false));
         }
      }
   }

   @Override
   public void onDisable() {
      this.gemerkt = null;
      if (this.inGame()) {
         this.player().setDeltaMovement(Vec3.ZERO);
         this.player().fallDistance = 0.0;
      }
   }

   @Override
   public String hudSuffix() {
      return this.modus.get();
   }
}
