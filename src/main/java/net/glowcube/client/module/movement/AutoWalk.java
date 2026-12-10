package net.glowcube.client.module.movement;

import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.ModeSetting;

public final class AutoWalk extends Module {
   private final ModeSetting richtung = this.register(
      new ModeSetting("Richtung", "Wohin gelaufen wird", "Vorwaerts", "Vorwaerts", "Rueckwaerts", "Links", "Rechts")
   );
   private final BooleanSetting beiEingabe = this.register(
      new BooleanSetting("Bei Eingabe aus", "Abschalten, sobald man selbst eine Bewegungstaste drueckt", false)
   );
   private final BooleanSetting beiHoehe = this.register(new BooleanSetting("Bei Hoehenaenderung aus", "Abschalten, sobald es auf- oder abwaerts geht", false));
   private final BooleanSetting sprint = this.register(new BooleanSetting("Sprinten", "Dabei sprinten", true));
   private final BooleanSetting keineLeeren = this.register(
      new BooleanSetting("Keine leeren Chunks", "Am Rand des Geladenen stehenbleiben statt hineinzulaufen", true)
   );

   public AutoWalk() {
      super("AutoWalk", "Laeuft von allein weiter", Category.MOVEMENT);
   }

   @Override
   public void onDisable() {
      this.loslassen();
   }

   @Override
   public void onTick() {
      if (this.beiHoehe.get() && this.player().yo != this.player().getY()) {
         this.setEnabled(false);
      } else if (this.beiEingabe.get() && this.eigeneEingabe()) {
         this.setEnabled(false);
      } else if (this.keineLeeren.get() && this.vorUngeladenem()) {
         this.loslassen();
      } else {
         String var1 = this.richtung.get();
         switch (var1) {
            case "Vorwaerts":
               mc.options.keyUp.setDown(true);
               break;
            case "Rueckwaerts":
               mc.options.keyDown.setDown(true);
               break;
            case "Links":
               mc.options.keyLeft.setDown(true);
               break;
            case "Rechts":
               mc.options.keyRight.setDown(true);
         }

         if (this.sprint.get() && this.richtung.is("Vorwaerts")) {
            this.player().setSprinting(true);
         }
      }
   }

   private boolean vorUngeladenem() {
      double x = this.player().getX() + this.player().getDeltaMovement().x * 2.0;
      double z = this.player().getZ() + this.player().getDeltaMovement().z * 2.0;
      return !this.level().getChunkSource().hasChunk((int)(x / 16.0), (int)(z / 16.0));
   }

   private boolean eigeneEingabe() {
      boolean quer = mc.options.keyLeft.isDown() || mc.options.keyRight.isDown();
      boolean laengs = mc.options.keyUp.isDown() || mc.options.keyDown.isDown();
      String var3 = this.richtung.get();

      return switch (var3) {
         case "Vorwaerts", "Rueckwaerts" -> quer || mc.options.keyJump.isDown() || mc.options.keyShift.isDown();
         default -> laengs || mc.options.keyJump.isDown() || mc.options.keyShift.isDown();
      };
   }

   private void loslassen() {
      mc.options.keyUp.setDown(false);
      mc.options.keyDown.setDown(false);
      mc.options.keyLeft.setDown(false);
      mc.options.keyRight.setDown(false);
      if (this.inGame()) {
         this.player().setSprinting(false);
      }
   }

   @Override
   public String hudSuffix() {
      return this.richtung.get();
   }
}
