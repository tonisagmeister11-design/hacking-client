package net.glowcube.client.module.world;

import java.util.ArrayList;
import java.util.List;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;

public final class FakeLag extends Module {
   private final ModeSetting modus = this.register(
      new ModeSetting("Modus", "Dauerhaft sammelt, bis du ausschaltest. Puls leert regelmaessig.", "Dauerhaft", "Dauerhaft", "Puls")
   );
   private final BooleanSetting grenzeAn = this.register(new BooleanSetting("Zeitgrenze", "Nach einer Weile von selbst abschalten", false));
   private final NumberSetting grenze = this.register(new NumberSetting("Sekunden", "Wie lange, bevor abgeschaltet wird", 5.0, 0.0, 15.0, 1.0));
   private final NumberSetting puls = this.register(new NumberSetting("Pulslaenge", "Sekunden zwischen zwei Entladungen", 1.0, 0.0, 5.0, 1.0));
   private final List<ServerboundMovePlayerPacket> stapel = new ArrayList<>();
   private long start;

   public FakeLag() {
      super("FakeLag", "Haelt Bewegungspakete zurueck und laesst sie gebuendelt los", Category.EXPLOIT);
   }

   @Override
   public void onEnable() {
      this.start = System.currentTimeMillis();
      this.stapel.clear();
   }

   @Override
   public void onDisable() {
      if (this.inGame()) {
         this.entladen();
      }

      this.stapel.clear();
   }

   @Override
   public boolean onPacketSend(Packet<?> packet) {
      if (packet instanceof ServerboundMovePlayerPacket bewegung) {
         this.stapel.add(bewegung);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public void onTick() {
      long vergangen = System.currentTimeMillis() - this.start;
      if (this.modus.is("Dauerhaft")) {
         if (this.grenzeAn.get() && vergangen > this.grenze.get() * 1000.0) {
            this.setEnabled(false);
         }
      } else if (vergangen > this.puls.get() * 1000.0) {
         this.setEnabled(false);
         this.setEnabled(true);
      }
   }

   private void entladen() {
      for (ServerboundMovePlayerPacket paket : new ArrayList<>(this.stapel)) {
         if (!(paket instanceof Rot)) {
            this.player().connection.send(paket);
         }
      }

      this.stapel.clear();
   }

   @Override
   public String hudSuffix() {
      return this.stapel.isEmpty() ? null : String.valueOf(this.stapel.size());
   }
}
