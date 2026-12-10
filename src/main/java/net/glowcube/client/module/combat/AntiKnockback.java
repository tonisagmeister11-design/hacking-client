package net.glowcube.client.module.combat;

import java.lang.reflect.Method;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;

public final class AntiKnockback extends Module {
   private static Method idZugriff;
   private static boolean idGesucht;

   public AntiKnockback() {
      super("AntiKnockback", "Kein Rueckstoss beim Getroffenwerden", Category.COMBAT);
   }

   @Override
   public boolean onPacketReceive(Packet<?> packet) {
      return !this.inGame() ? false : packet instanceof ClientboundSetEntityMotionPacket p && wesenNummer(p) == this.player().getId();
   }

   private static int wesenNummer(ClientboundSetEntityMotionPacket p) {
      if (!idGesucht) {
         idGesucht = true;

         for (String name : new String[]{"id", "getId"}) {
            try {
               idZugriff = ClientboundSetEntityMotionPacket.class.getMethod(name);
               break;
            } catch (NoSuchMethodException var7) {
            }
         }
      }

      if (idZugriff == null) {
         return -1;
      } else {
         try {
            return (Integer)idZugriff.invoke(p);
         } catch (ReflectiveOperationException var6) {
            return -1;
         }
      }
   }
}
