package net.glowcube.client.module.combat;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.mixin.LivingEntityAccessor;
import net.glowcube.client.render.Netz;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Criticals extends Module {
   private final ModeSetting modus = this.register(
      new ModeSetting("Modus", "Wie der kritische Treffer erzwungen wird", "Paket", "Aus", "Paket", "NCP neu", "NCP alt", "Sprung", "Huepfer")
   );
   private final BooleanSetting nurKillAura = this.register(
      new BooleanSetting("Nur mit KillAura", "Nur zuschlagen lassen, wenn KillAura das Ziel gewaehlt hat", false)
   );
   private final BooleanSetting keule = this.register(new BooleanSetting("Keulenschlag", "Mit einer Keule immer den Schmetterschlag ausloesen", true));
   private final NumberSetting zusatzHoehe = this.register(
      new NumberSetting("Zusatzhoehe", "Wie viel Fallhoehe die Keule zusaetzlich melden soll", 0.0, 0.0, 100.0, 1.0)
   );
   private Packet<?> schlagPaket;
   private Packet<?> schwungPaket;
   private boolean sendenAusstehend;
   private int wartetakte;
   private double letztesY;
   private boolean wartetAufScheitel;

   public Criticals() {
      super("Criticals", "Erzwingt kritische Treffer", Category.COMBAT);
   }

   @Override
   public void onEnable() {
      this.schlagPaket = null;
      this.schwungPaket = null;
      this.sendenAusstehend = false;
      this.wartetakte = 0;
      this.letztesY = 0.0;
      this.wartetAufScheitel = false;
   }

   @Override
   public boolean onPacketSend(Packet<?> packet) {
      if (!this.inGame() || this.modus.is("Aus")) {
         return false;
      } else if (packet instanceof ServerboundInteractPacket schlag) {
         if (this.keule.get() && this.player().getMainHandItem().getItem() instanceof MaceItem) {
            if (this.player().isFallFlying()) {
               return false;
            } else {
               this.melden(0.0);
               this.melden(1.501 + this.zusatzHoehe.get());
               this.melden(0.0);
               return false;
            }
         } else if (this.kritUnmoeglich()) {
            return false;
         } else {
            Entity ziel = this.level().getEntity(Netz.interaktZielId(schlag));
            if (!(ziel instanceof LivingEntity)) {
               return false;
            } else if (this.nurKillAura.get() && ziel != KillAura.aktuellesZiel()) {
               return false;
            } else {
               String var4 = this.modus.get();
               switch (var4) {
                  case "Paket":
                     this.melden(0.0625);
                     this.melden(0.0);
                     break;
                  case "NCP neu":
                     this.melden(8.0E-7);
                     this.melden(0.0);
                     break;
                  case "NCP alt":
                     this.melden(0.11);
                     this.melden(0.1100013579);
                     this.melden(1.3579E-6);
                     break;
                  case "Sprung":
                  case "Huepfer":
                     if (!this.sendenAusstehend) {
                        this.sendenAusstehend = true;
                        this.schlagPaket = packet;
                        if (this.modus.is("Sprung")) {
                           ((LivingEntityAccessor)this.player()).glowcube$springen();
                           this.wartetAufScheitel = true;
                           this.letztesY = this.player().getY();
                        } else {
                           Vec3 tempo = this.player().getDeltaMovement();
                           this.player().setDeltaMovement(tempo.x, 0.25, tempo.z);
                           this.wartetakte = 4;
                        }

                        return true;
                     }
               }

               return false;
            }
         }
      } else {
         if (Netz.istSchwungPaket(packet) && !this.modus.is("Paket")) {
            if (this.kritUnmoeglich()) {
               return false;
            }

            if (this.sendenAusstehend && this.schwungPaket == null) {
               this.schwungPaket = packet;
               return true;
            }
         }

         return false;
      }
   }

   @Override
   public void onTick() {
      if (this.sendenAusstehend) {
         if (this.modus.is("Sprung") && this.wartetAufScheitel) {
            double jetzt = this.player().getY();
            if (jetzt <= this.letztesY) {
               this.wartetAufScheitel = false;
               this.wartetakte = 0;
            }

            this.letztesY = jetzt;
         } else if (this.wartetakte > 0) {
            this.wartetakte--;
         } else if (this.schlagPaket != null && this.schwungPaket != null) {
            this.player().connection.send(this.schlagPaket);
            this.player().connection.send(this.schwungPaket);
            this.schlagPaket = null;
            this.schwungPaket = null;
            this.sendenAusstehend = false;
         } else {
            this.sendenAusstehend = false;
         }
      }
   }

   private void melden(double hoehe) {
      this.player().connection.send(new Pos(this.player().getX(), this.player().getY() + hoehe, this.player().getZ(), false, false));
   }

   private boolean kritUnmoeglich() {
      return (this.modus.is("Sprung") || this.modus.is("Huepfer")) && this.inSpinnweben()
         ? true
         : !this.player().onGround() || this.player().isInWater() || this.player().isInLava() || this.player().onClimbable();
   }

   private boolean inSpinnweben() {
      return this.level().getBlockState(this.player().blockPosition()).is(Blocks.COBWEB)
         || this.level().getBlockState(this.player().blockPosition().above()).is(Blocks.COBWEB);
   }

   @Override
   public String hudSuffix() {
      return this.modus.get();
   }
}
