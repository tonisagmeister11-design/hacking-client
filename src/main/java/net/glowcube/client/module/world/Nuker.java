package net.glowcube.client.module.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BlockListSetting;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.mixin.MultiPlayerGameModeAccessor;
import net.glowcube.client.render.Netz;
import net.glowcube.client.util.BlockUtils;
import net.glowcube.client.util.Rotations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Nuker extends Module {
   private final ModeSetting form = this.register(new ModeSetting("Form", "Kugel, Quader oder Wuerfel", "Kugel", "Kugel", "Quader", "Wuerfel"));
   private final ModeSetting betriebsart = this.register(
      new ModeSetting("Betriebsart", "Alles, nur nach unten einebnen, oder nur sofort brechende Bloecke", "Einebnen", "Alles", "Einebnen", "Zerschlagen")
   );
   private final NumberSetting reichweite = this.register(new NumberSetting("Reichweite", "Radius bei Kugel und Wuerfel", 4.0, 1.0, 6.0, 0.5));
   private final NumberSetting nachOben = this.register(new NumberSetting("Nach oben", "Quader: Bloecke ueber dir", 1.0, 0.0, 6.0, 1.0));
   private final NumberSetting nachUnten = this.register(new NumberSetting("Nach unten", "Quader: Bloecke unter dir", 1.0, 0.0, 6.0, 1.0));
   private final NumberSetting nachLinks = this.register(new NumberSetting("Nach links", "Quader: Bloecke links", 1.0, 0.0, 6.0, 1.0));
   private final NumberSetting nachRechts = this.register(new NumberSetting("Nach rechts", "Quader: Bloecke rechts", 1.0, 0.0, 6.0, 1.0));
   private final NumberSetting nachVorn = this.register(new NumberSetting("Nach vorn", "Quader: Bloecke vor dir", 1.0, 0.0, 6.0, 1.0));
   private final NumberSetting nachHinten = this.register(new NumberSetting("Nach hinten", "Quader: Bloecke hinter dir", 1.0, 0.0, 6.0, 1.0));
   private final NumberSetting durchWaende = this.register(
      new NumberSetting("Durch Waende", "Reichweite fuer Bloecke, die man nicht sieht", 4.5, 0.0, 6.0, 0.5)
   );
   private final NumberSetting pause = this.register(new NumberSetting("Pause", "Ticks zwischen zwei Bloecken", 0.0, 0.0, 20.0, 1.0));
   private final NumberSetting proTick = this.register(new NumberSetting("Bloecke je Tick", "Wie viele Bloecke hoechstens gleichzeitig", 1.0, 1.0, 64.0, 1.0));
   private final ModeSetting reihenfolge = this.register(
      new ModeSetting("Reihenfolge", "Welcher Block zuerst drankommt", "Naechster", "Naechster", "Fernster", "Von oben", "Ohne")
   );
   private final BooleanSetting paketAbbau = this.register(
      new BooleanSetting("Paketabbau", "Abbau ueber Pakete statt ueber die Spielmechanik - schneller, faellt aber auf", false)
   );
   private final BooleanSetting nurPassendesWerkzeug = this.register(
      new BooleanSetting("Nur passendes Werkzeug", "Nichts anfassen, wofuer das Werkzeug in der Hand nichts taugt", false)
   );
   private final BooleanSetting drehen = this.register(new BooleanSetting("Drehen", "Dem Server die passende Blickrichtung melden", true));
   private final BooleanSetting schwingen = this.register(new BooleanSetting("Schwingen", "Die Hand sichtbar bewegen", true));
   private final ModeSetting listenArt = this.register(
      new ModeSetting("Listenart", "Schwarz sperrt die Liste, Weiss erlaubt nur sie", "Schwarzliste", "Schwarzliste", "Weissliste")
   );
   private final BlockListSetting liste = this.register(new BlockListSetting("Bloecke", "Die Liste zur eingestellten Listenart", "bedrock"));
   private final List<BlockPos> gefunden = new ArrayList<>();
   private final MutableBlockPos letzter = new MutableBlockPos();
   private boolean ersterBlock;
   private int wartetakt;
   private int leerlauf;

   public Nuker() {
      super("Nuker", "Baut alles im Umkreis ab", Category.WORLD);
   }

   @Override
   public void onEnable() {
      this.ersterBlock = true;
      this.wartetakt = 0;
      this.leerlauf = 0;
      this.gefunden.clear();
   }

   @Override
   public void onTick() {
      if (this.wartetakt > 0) {
         this.wartetakt--;
      } else {
         this.sammeln();
         this.sortieren();
         if (this.gefunden.isEmpty()) {
            if (this.leerlauf++ >= this.pause.getInt()) {
               this.ersterBlock = true;
            }
         } else {
            this.leerlauf = 0;
            if (!this.ersterBlock && !this.letzter.equals(this.gefunden.get(0))) {
               this.wartetakt = this.pause.getInt();
               this.letzter.set((Vec3i)this.gefunden.get(0));
               if (this.wartetakt > 0) {
                  return;
               }
            }

            int gezaehlt = 0;

            for (BlockPos pos : this.gefunden) {
               if (gezaehlt >= this.proTick.getInt()) {
                  break;
               }

               boolean sofort = this.sofortAbbaubar(pos);
               if (this.drehen.get()) {
                  Rotations.rotate(Rotations.getYaw(pos), Rotations.getPitch(pos), 20, () -> this.abbauen(pos));
               } else {
                  this.abbauen(pos);
               }

               this.letzter.set(pos);
               gezaehlt++;
               if (!sofort && !this.paketAbbau.get()) {
                  break;
               }
            }

            this.ersterBlock = false;
            this.gefunden.clear();
         }
      }
   }

   private void sammeln() {
      this.gefunden.clear();
      double pX = this.player().getX();
      double pY = this.player().getY();
      double pZ = this.player().getZ();
      BlockPos mitte = this.player().blockPosition();
      int r = (int)Math.ceil(this.reichweite.get());
      AABB quader = this.quaderGrenzen();
      int weite = this.form.is("Quader")
         ? 1 + Math.max(Math.max(this.nachHinten.getInt(), this.nachRechts.getInt()), Math.max(this.nachVorn.getInt(), this.nachLinks.getInt()))
         : r;
      int hoehe = this.form.is("Quader") ? 1 + Math.max(this.nachOben.getInt(), this.nachUnten.getInt()) : r;
      double reichweiteQuadrat = this.reichweite.get() * this.reichweite.get();
      MutableBlockPos probe = new MutableBlockPos();

      for (int dx = -weite; dx <= weite; dx++) {
         for (int dy = -hoehe; dy <= hoehe; dy++) {
            for (int dz = -weite; dz <= weite; dz++) {
               probe.set(mitte.getX() + dx, mitte.getY() + dy, mitte.getZ() + dz);
               Vec3 zentrum = Vec3.atCenterOf(probe);
               String formName = this.form.get();
               switch (formName) {
                  case "Kugel":
                     if (zentrum.distanceToSqr(pX, pY, pZ) > reichweiteQuadrat) {
                        continue;
                     }
                     break;
                  case "Wuerfel":
                     if (schachbrett(mitte, probe) >= this.reichweite.get()) {
                        continue;
                     }
                     break;
                  default:
                     if (quader == null || !quader.contains(zentrum)) {
                        continue;
                     }
               }

               if (!this.betriebsart.is("Einebnen") || !(probe.getY() + 0.5 < pY)) {
                  BlockState zustand = this.level().getBlockState(probe);
                  if (!zustand.isAir()
                     && (!this.betriebsart.is("Zerschlagen") || zustand.getDestroySpeed(this.level(), probe) == 0.0F)
                     && (!this.nurPassendesWerkzeug.get() || this.player().getMainHandItem().isCorrectToolForDrops(zustand))
                     && BlockUtils.kannAbbauen(probe, zustand)
                     && !this.ausserReichweite(probe)) {
                     String id = BuiltInRegistries.BLOCK.getKey(zustand.getBlock()).toString();
                     boolean drauf = this.liste.contains(id);
                     if (this.listenArt.is("Weissliste") ? drauf : !drauf) {
                        this.gefunden.add(probe.immutable());
                     }
                  }
               }
            }
         }
      }
   }

   private AABB quaderGrenzen() {
      if (!this.form.is("Quader")) {
         return null;
      } else {
         double pX = this.player().getX();
         double pY = this.player().getY();
         double pZ = this.player().getZ();
         Direction blick = this.player().getDirection();
         double x1;
         double z1;
         double x2;
         double z2;
         switch (blick) {
            case SOUTH:
               x1 = pX + 1.0 - (this.nachRechts.get() + 1.0);
               z1 = pZ + 1.0 - (this.nachHinten.get() + 1.0);
               x2 = pX + 1.0 + this.nachLinks.get();
               z2 = pZ + 1.0 + this.nachVorn.get();
               break;
            case WEST:
               x1 = pX - this.nachVorn.get();
               z1 = pZ - this.nachRechts.get();
               x2 = pX + this.nachHinten.get() + 1.0;
               z2 = pZ + this.nachLinks.get() + 1.0;
               break;
            case NORTH:
               x1 = pX + 1.0 - (this.nachLinks.get() + 1.0);
               z1 = pZ + 1.0 - (this.nachVorn.get() + 1.0);
               x2 = pX + 1.0 + this.nachRechts.get();
               z2 = pZ + 1.0 + this.nachHinten.get();
               break;
            default:
               x1 = pX + 1.0 - (this.nachHinten.get() + 1.0);
               z1 = pZ - this.nachLinks.get();
               x2 = pX + 1.0 + this.nachVorn.get();
               z2 = pZ + this.nachRechts.get() + 1.0;
         }

         double y1 = Math.ceil(pY) - this.nachUnten.get();
         double y2 = Math.ceil(pY + this.nachOben.get() + 1.0);
         if (this.betriebsart.is("Einebnen")) {
            y1 = Math.floor(pY + 0.5);
         }

         return new AABB(x1, y1, z1, x2, y2, z2);
      }
   }

   private static int schachbrett(BlockPos a, BlockPos b) {
      return Math.max(Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY())), Math.abs(a.getZ() - b.getZ()));
   }

   private boolean ausserReichweite(BlockPos pos) {
      Vec3 zentrum = Vec3.atCenterOf(pos);
      BlockHitResult treffer = this.level().clip(new ClipContext(this.player().getEyePosition(), zentrum, Block.COLLIDER, Fluid.NONE, this.player()));
      if (treffer.getType() == Type.BLOCK && treffer.getBlockPos().equals(pos)) {
         return false;
      } else {
         double erlaubt = this.durchWaende.get();
         return this.player().getEyePosition().distanceToSqr(zentrum) > erlaubt * erlaubt;
      }
   }

   private void sortieren() {
      double pX = this.player().getX();
      double pY = this.player().getY();
      double pZ = this.player().getZ();
      String var7 = this.reihenfolge.get();
      switch (var7) {
         case "Von oben":
            this.gefunden.sort(Comparator.comparingDouble(p -> -p.getY()));
         case "Ohne":
            break;
         default:
            int richtung = this.reihenfolge.is("Naechster") ? 1 : -1;
            this.gefunden.sort(Comparator.comparingDouble(p -> Vec3.atCenterOf(p).distanceToSqr(pX, pY, pZ) * richtung));
      }
   }

   private boolean sofortAbbaubar(BlockPos pos) {
      if (this.player().isCreative()) {
         return true;
      } else {
         BlockState zustand = this.level().getBlockState(pos);
         float haerte = zustand.getDestroySpeed(this.level(), pos);
         if (haerte < 0.0F) {
            return false;
         } else if (haerte == 0.0F) {
            return true;
         } else {
            int teiler = this.player().hasCorrectToolForDrops(zustand) ? 30 : 100;
            return this.player().getDestroySpeed(zustand) / haerte / teiler >= 1.0F;
         }
      }
   }

   private void abbauen(BlockPos pos) {
      if (this.paketAbbau.get()) {
         Direction seite = BlockUtils.naechsteSetzSeite(pos);
         if (seite == null) {
            seite = Direction.UP;
         }

         Direction gewaehlt = seite;
         ((MultiPlayerGameModeAccessor)mc.gameMode)
            .glowcube$vorhersagen(mc.level, folge -> new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, pos, gewaehlt, folge));
         if (this.schwingen.get()) {
            Netz.schwingen(InteractionHand.MAIN_HAND);
         } else {
            Netz.schwungSenden(InteractionHand.MAIN_HAND);
         }

         ((MultiPlayerGameModeAccessor)mc.gameMode)
            .glowcube$vorhersagen(mc.level, folge -> new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, pos, gewaehlt, folge));
      } else {
         BlockUtils.abbauen(pos, this.schwingen.get());
      }
   }

   @Override
   public String hudSuffix() {
      return this.betriebsart.get();
   }
}
