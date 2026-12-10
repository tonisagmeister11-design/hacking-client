package net.glowcube.client.module.hud;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.glowcube.client.hud.Meldungen;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.player.Player;

public final class TotemPops extends HudModul {
   private static final byte TOTEM = 35;
   private static final byte TOD = 3;
   private static TotemPops instanz;
   private final BooleanSetting melden = this.register(new BooleanSetting("Melden", "Jeden Pop als Benachrichtigung zeigen", true));
   private final BooleanSetting selbst = this.register(new BooleanSetting("Eigene", "Auch die eigenen Pops zaehlen", true));
   private final ConcurrentLinkedQueue<ClientboundEntityEventPacket> eingang = new ConcurrentLinkedQueue<>();
   private final Map<String, Integer> pops = new LinkedHashMap<>();
   private final List<String> zeilen = new ArrayList<>();

   public TotemPops() {
      super("Totem-Pops", "Zaehlt die verbrauchten Totems jedes Spielers", true, Category.PVP_HUD);
      instanz = this;
   }

   @Override
   public void onEnable() {
      this.pops.clear();
      this.eingang.clear();
   }

   @Override
   public boolean onPacketReceive(Packet<?> packet) {
      if (packet instanceof ClientboundEntityEventPacket ereignis) {
         this.eingang.add(ereignis);
      }

      return false;
   }

   @Override
   public void onTick() {
      ClientboundEntityEventPacket ereignis;
      while ((ereignis = this.eingang.poll()) != null) {
         if (ereignis.getEntity(this.level()) instanceof Player spieler && (this.selbst.get() || spieler != this.player())) {
            String name = spieler.getName().getString();
            if (ereignis.getEventId() == 35) {
               int n = this.pops.merge(name, 1, Integer::sum);
               if (this.melden.get()) {
                  Meldungen.melden(name + " hat ein Totem verbraucht (" + n + ")", -15043);
               }
            } else if (ereignis.getEventId() == 3 && this.pops.containsKey(name)) {
               int n = this.pops.remove(name);
               if (this.melden.get()) {
                  Meldungen.melden(name + " ist gestorben nach " + n + " Pops", -41107);
               }
            }
         }
      }
   }

   public static int anzahl(String name) {
      return instanz == null ? 0 : instanz.pops.getOrDefault(name, 0);
   }

   @Override
   public void vorbereiten() {
      this.zeilen.clear();

      for (Entry<String, Integer> e : this.pops.entrySet()) {
         this.zeilen.add(e.getKey() + ": " + e.getValue());
      }
   }

   @Override
   public float breite(HudZeichner z) {
      float w = 60.0F;

      for (String zeile : this.zeilen) {
         w = Math.max(w, (float)(z.breite(zeile) + 8));
      }

      return w;
   }

   @Override
   public float hoehe() {
      return this.zeilen.isEmpty() ? 0.0F : this.zeilen.size() * 10 + 14;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
      z.rundRect(x, y, this.breite(z), this.hoehe(), 3.0F, -1726999520);
      z.text("Totem-Pops", x + 4.0F, y + 3.0F, -12848940, true);

      for (int i = 0; i < this.zeilen.size(); i++) {
         z.text(this.zeilen.get(i), x + 4.0F, y + 14.0F + i * 10, -854529, true);
      }
   }
}
