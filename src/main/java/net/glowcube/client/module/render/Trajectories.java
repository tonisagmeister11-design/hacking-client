package net.glowcube.client.module.render;

import java.util.ArrayList;
import java.util.List;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.render.WeltRender;
import net.glowcube.client.util.ColorUtil;
import net.glowcube.client.util.Theme;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Trajectories extends Module {
   private final BooleanSetting genau = this.register(new BooleanSetting("Genau", "Die eigene Geschwindigkeit einrechnen", true));
   private final BooleanSetting abgeschossene = this.register(new BooleanSetting("Fliegende", "Auch Bahnen bereits fliegender Geschosse zeichnen", true));
   private final NumberSetting schritte = this.register(new NumberSetting("Schritte", "Wie weit vorausgerechnet wird", 300.0, 20.0, 600.0, 10.0));
   private static final Trajectories.Bewegung EI = new Trajectories.Bewegung(1.5F, 0.0F, 0.03, 0.99F, 0.8F, Trajectories.Art.GEWORFEN);
   private static final Trajectories.Bewegung PERLE = new Trajectories.Bewegung(1.5F, 0.0F, 0.03, 0.99F, 0.8F, Trajectories.Art.GEWORFEN);
   private static final Trajectories.Bewegung SCHNEEBALL = new Trajectories.Bewegung(1.5F, 0.0F, 0.03, 0.99F, 0.8F, Trajectories.Art.GEWORFEN);
   private static final Trajectories.Bewegung ERFAHRUNG = new Trajectories.Bewegung(0.7F, -20.0F, 0.07, 0.99F, 0.8F, Trajectories.Art.GEWORFEN);
   private static final Trajectories.Bewegung VERWEILTRANK = new Trajectories.Bewegung(0.5F, -20.0F, 0.05, 0.99F, 0.8F, Trajectories.Art.GEWORFEN);
   private static final Trajectories.Bewegung WURFTRANK = new Trajectories.Bewegung(0.5F, -20.0F, 0.05, 0.99F, 0.8F, Trajectories.Art.GEWORFEN);
   private static final Trajectories.Bewegung WINDLADUNG = new Trajectories.Bewegung(1.5F, 0.0F, 0.0, 1.0F, 1.0F, Trajectories.Art.GEWORFEN);
   private static final Trajectories.Bewegung PFEIL = new Trajectories.Bewegung(0.0F, 0.0F, 0.05, 0.99F, 0.6F, Trajectories.Art.PFEIL);
   private static final Trajectories.Bewegung DREIZACK = new Trajectories.Bewegung(2.5F, 0.0F, 0.05, 0.99F, 0.99F, Trajectories.Art.PFEIL);
   private static final Trajectories.Bewegung RAKETE = new Trajectories.Bewegung(0.0F, 0.0F, 0.0, 1.0F, 1.0F, Trajectories.Art.SONSTIGES);
   private final List<Vec3> bahn = new ArrayList<>();

   public Trajectories() {
      super("Trajectories", "Zeigt, wo Pfeil, Perle oder Trank landen", Category.RENDER);
   }

   @Override
   public void onWorldRender(WeltRender render) {
      if (this.inGame()) {
         ItemStack inHand = this.player().getMainHandItem();
         Trajectories.Bewegung daten = this.zuItem(inHand);
         if (daten == null) {
            inHand = this.player().getOffhandItem();
            daten = this.zuItem(inHand);
         }

         if (daten != null) {
            this.rechnen(daten, inHand);
            this.zeichnen(render, Theme.accentStart());
         }

         if (this.abgeschossene.get()) {
            for (Entity wesen : this.level().entitiesForRendering()) {
               if (wesen instanceof Projectile geschoss) {
                  Trajectories.Bewegung art = this.zuWesen(geschoss);
                  if (art != null) {
                     this.rechnenAbFlug(geschoss, art);
                     this.zeichnen(render, ColorUtil.fade(Theme.accentEnd(), 0.55F));
                  }
               }
            }
         }
      }
   }

   private Trajectories.Bewegung zuItem(ItemStack stack) {
      if (stack.getItem() instanceof BowItem) {
         int gehalten = this.player().getTicksUsingItem();
         float ladung = BowItem.getPowerForTime(gehalten);
         if (ladung <= 0.1F) {
            ladung = 1.0F;
         }

         return new Trajectories.Bewegung(ladung * 3.0F, PFEIL.neigung(), PFEIL.schwerkraft(), PFEIL.luft(), PFEIL.wasser(), Trajectories.Art.PFEIL);
      } else if (stack.getItem() instanceof CrossbowItem) {
         return new Trajectories.Bewegung(3.15F, PFEIL.neigung(), PFEIL.schwerkraft(), PFEIL.luft(), PFEIL.wasser(), Trajectories.Art.PFEIL);
      } else if (stack.is(Items.TRIDENT)) {
         return DREIZACK;
      } else if (stack.is(Items.SNOWBALL)) {
         return SCHNEEBALL;
      } else if (stack.is(Items.EGG)) {
         return EI;
      } else if (stack.is(Items.ENDER_PEARL)) {
         return PERLE;
      } else if (stack.is(Items.EXPERIENCE_BOTTLE)) {
         return ERFAHRUNG;
      } else if (stack.is(Items.SPLASH_POTION)) {
         return WURFTRANK;
      } else if (stack.is(Items.LINGERING_POTION)) {
         return VERWEILTRANK;
      } else if (stack.is(Items.WIND_CHARGE)) {
         return WINDLADUNG;
      } else {
         return stack.is(Items.FIREWORK_ROCKET) ? RAKETE : null;
      }
   }

   private Trajectories.Bewegung zuWesen(Projectile geschoss) {
      String typ = geschoss.getType().toString();
      if (typ.contains("arrow")) {
         return PFEIL;
      } else if (typ.contains("trident")) {
         return DREIZACK;
      } else if (typ.contains("ender_pearl")) {
         return PERLE;
      } else if (typ.contains("snowball")) {
         return SCHNEEBALL;
      } else if (typ.contains("egg")) {
         return EI;
      } else if (typ.contains("experience_bottle")) {
         return ERFAHRUNG;
      } else {
         return typ.contains("potion") ? WURFTRANK : null;
      }
   }

   private void rechnen(Trajectories.Bewegung daten, ItemStack stack) {
      this.bahn.clear();
      double gier = Math.toRadians(this.player().getYRot());
      double neigung = Math.toRadians(this.player().getXRot() + daten.neigung());
      Vec3 ort = this.player().getEyePosition().add(0.0, -0.1, 0.0);
      Vec3 tempo = new Vec3(
            -Math.sin(gier) * Math.cos(Math.toRadians(this.player().getXRot())),
            -Math.sin(neigung),
            Math.cos(gier) * Math.cos(Math.toRadians(this.player().getXRot()))
         )
         .normalize()
         .scale(daten.tempo());
      if (this.genau.get()) {
         Vec3 eigen = this.player().getDeltaMovement();
         tempo = tempo.add(eigen.x, this.player().onGround() ? 0.0 : eigen.y, eigen.z);
      }

      this.simulieren(ort, tempo, daten);
   }

   private void rechnenAbFlug(Entity geschoss, Trajectories.Bewegung daten) {
      this.bahn.clear();
      this.simulieren(geschoss.position(), geschoss.getDeltaMovement(), daten);
   }

   private void simulieren(Vec3 ort, Vec3 tempo, Trajectories.Bewegung daten) {
      this.bahn.add(ort);
      int hoechstens = this.schritte.getInt();

      for (int i = 0; i < hoechstens; i++) {
         Vec3 vorher = ort;
         boolean imWasser = !this.level().getBlockState(BlockPos.containing(ort)).getFluidState().isEmpty();
         float widerstand = imWasser ? daten.wasser() : daten.luft();
         switch (daten.art()) {
            case GEWORFEN:
               tempo = tempo.subtract(0.0, daten.schwerkraft(), 0.0).scale(widerstand);
               ort = ort.add(tempo);
               break;
            case PFEIL:
               ort = ort.add(tempo);
               tempo = tempo.scale(widerstand).subtract(0.0, daten.schwerkraft(), 0.0);
               break;
            default:
               tempo = tempo.subtract(0.0, daten.schwerkraft(), 0.0);
               ort = ort.add(tempo);
               tempo = tempo.scale(widerstand);
         }

         if (ort.y < this.level().getMinY()) {
            return;
         }

         if (!this.level().getChunkSource().hasChunk((int)(ort.x / 16.0), (int)(ort.z / 16.0))) {
            return;
         }

         this.bahn.add(ort);
         BlockHitResult treffer = this.level().clip(new ClipContext(vorher, ort, Block.COLLIDER, Fluid.NONE, this.player()));
         if (treffer.getType() != Type.MISS) {
            this.bahn.set(this.bahn.size() - 1, treffer.getLocation());
            return;
         }
      }
   }

   private void zeichnen(WeltRender render, int farbe) {
      for (int i = 1; i < this.bahn.size(); i++) {
         render.linie(this.bahn.get(i - 1), this.bahn.get(i), farbe);
      }

      if (this.bahn.size() > 1) {
         Vec3 ende = this.bahn.get(this.bahn.size() - 1);
         render.box(new AABB(ende.subtract(0.15, 0.15, 0.15), ende.add(0.15, 0.15, 0.15)), farbe, true);
      }
   }

   private static enum Art {
      GEWORFEN,
      PFEIL,
      SONSTIGES;
   }

   private record Bewegung(float tempo, float neigung, double schwerkraft, float luft, float wasser, Trajectories.Art art) {
   }
}
