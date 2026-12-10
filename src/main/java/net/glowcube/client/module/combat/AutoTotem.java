package net.glowcube.client.module.combat;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.util.FindItemResult;
import net.glowcube.client.util.InvUtils;
import net.glowcube.client.util.PlayerUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

public final class AutoTotem extends Module {
   private final ModeSetting modus = this.register(new ModeSetting("Modus", "Klug greift bei Gefahr zu, Streng haelt immer eines", "Klug", "Klug", "Streng"));
   private final NumberSetting pause = this.register(new NumberSetting("Pause", "Ticks zwischen zwei Griffen in den Rucksack", 0.0, 0.0, 20.0, 1.0));
   private final NumberSetting leben = this.register(new NumberSetting("Leben", "Ab wie wenig verbleibendem Leben zugegriffen wird", 10.0, 0.0, 36.0, 1.0));
   private final BooleanSetting elytra = this.register(new BooleanSetting("Elytra", "Beim Elytra-Flug immer ein Totem halten", true));
   private final BooleanSetting sturz = this.register(new BooleanSetting("Sturz", "Auch drohenden Sturzschaden einrechnen", true));
   private final BooleanSetting explosion = this.register(new BooleanSetting("Explosion", "Auch drohenden Explosionsschaden einrechnen", true));
   private boolean haelt;
   private int totems;
   private int takte;

   public AutoTotem() {
      super("AutoTotem", "Haelt ein Totem in der Zweithand", Category.COMBAT);
   }

   @Override
   public void onEnable() {
      this.haelt = false;
      this.takte = 0;
   }

   @Override
   public void onTick() {
      FindItemResult fund = InvUtils.finde(Items.TOTEM_OF_UNDYING);
      this.totems = fund.count();
      if (this.totems <= 0) {
         this.haelt = false;
      } else if (this.takte < this.pause.getInt()) {
         this.takte++;
      } else {
         float uebrig = PlayerUtils.lebenGesamt(this.player()) - PlayerUtils.moeglicherSchaden(this.explosion.get(), this.sturz.get());
         boolean knapp = uebrig <= this.leben.get();
         boolean imFlug = this.elytra.get() && this.player().getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA && this.player().isFallFlying();
         this.haelt = this.modus.is("Streng") || this.modus.is("Klug") && (knapp || imFlug);
         if (this.haelt && this.player().getOffhandItem().getItem() != Items.TOTEM_OF_UNDYING) {
            InvUtils.verschieben().von(fund.slot()).nachNebenhand();
         }

         this.takte = 0;
      }
   }

   @Override
   public boolean onPacketReceive(Packet<?> packet) {
      if (packet instanceof ClientboundEntityEventPacket ereignis
         && ereignis.getEventId() == 35
         && this.inGame()
         && this.player().equals(ereignis.getEntity(this.level()))) {
         this.takte = this.pause.getInt();
      }

      return false;
   }

   public boolean belegt() {
      return this.isEnabled() && this.haelt;
   }

   @Override
   public String hudSuffix() {
      return String.valueOf(this.totems);
   }
}
