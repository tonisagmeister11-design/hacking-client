package net.glowcube.client.module.werkzeug;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.hud.HudModul;
import net.glowcube.client.hud.HudZeichner;
import net.glowcube.client.hud.Meldungen;
import net.glowcube.client.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

public final class Benachrichtigungen extends HudModul {
   private final BooleanSetting spieler = this.register(new BooleanSetting("Spieler", "Melden, wenn ein Spieler in Sichtweite kommt oder geht", true));
   private final BooleanSetting leben = this.register(new BooleanSetting("Wenig Leben", "Melden, wenn das eigene Leben unter die Schwelle faellt", true));
   private final NumberSetting schwelle = this.register(
      new NumberSetting("Leben-Schwelle", "Ab so wenig Leben (Herzhaelften) wird gewarnt", 8.0, 1.0, 19.0, 1.0)
   );
   private final BooleanSetting ton = this.register(new BooleanSetting("Ton", "Leiser Ton bei jeder Meldung", true));
   private final NumberSetting dauer = this.register(new NumberSetting("Dauer", "Sekunden, die eine Meldung stehen bleibt", 4.0, 1.0, 15.0, 1.0));
   private final Set<String> bekannt = new HashSet<>();
   private boolean ersterTick = true;
   private boolean warNiedrig;

   public Benachrichtigungen() {
      super("Benachrichtigungen", "Meldungen oben in der Mitte statt im Chat", false, Category.WERKZEUG);
   }

   @Override
   public void onEnable() {
      this.ersterTick = true;
      this.bekannt.clear();
      Meldungen.ton = () -> {
         Minecraft mc = Minecraft.getInstance();
         if (this.ton.get() && mc.player != null) {
            mc.player.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), 0.5F, 1.8F);
         }
      };
   }

   @Override
   public void onDisable() {
      Meldungen.ton = null;
   }

   @Override
   public void onTick() {
      if (this.spieler.get()) {
         Set<String> jetzt = new HashSet<>();

         for (Player p : this.level().players()) {
            if (p != this.player()) {
               jetzt.add(p.getName().getString());
            }
         }

         if (!this.ersterTick) {
            for (String name : jetzt) {
               if (!this.bekannt.contains(name)) {
                  Meldungen.melden(name + " ist in Sichtweite", -15043);
               }
            }

            for (String namex : this.bekannt) {
               if (!jetzt.contains(namex)) {
                  Meldungen.melden(namex + " ist weg", -5195576);
               }
            }
         }

         this.bekannt.clear();
         this.bekannt.addAll(jetzt);
      }

      this.ersterTick = false;
      if (this.leben.get()) {
         boolean niedrig = this.player().getHealth() <= this.schwelle.get() && this.player().isAlive();
         if (niedrig && !this.warNiedrig) {
            Meldungen.melden("Wenig Leben: " + (int)Math.ceil(this.player().getHealth()) + " ❤", -41107);
         }

         this.warNiedrig = niedrig;
      }
   }

   @Override
   public boolean frei() {
      return true;
   }

   @Override
   public float breite(HudZeichner z) {
      return 0.0F;
   }

   @Override
   public float hoehe() {
      return 0.0F;
   }

   @Override
   public void zeichnen(HudZeichner z, float x, float y) {
   }

   @Override
   public void zeichnenFrei(HudZeichner z, int bildBreite, int bildHoehe) {
      long dauerMs = (long)(this.dauer.get() * 1000.0);
      List<Meldungen.Meldung> liste = Meldungen.aktuelle(dauerMs);
      float y = 26.0F;
      long jetzt = System.currentTimeMillis();

      for (Meldungen.Meldung m : liste) {
         long alter = jetzt - m.seit();
         float sicht = Math.min(1.0F, Math.min((float)alter / 250.0F, (float)(dauerMs - alter) / 500.0F));
         if (!(sicht <= 0.0F)) {
            float w = z.breite(m.text()) + 16;
            float x = (bildBreite - w) / 2.0F;
            float schub = (1.0F - Math.min(1.0F, (float)alter / 250.0F)) * -8.0F;
            z.rundRect(x, y + schub, w, 14.0F, 4.0F, ColorUtil.fade(-535817184, sicht));
            z.rect(x, y + schub + 2.0F, 2.0F, 10.0F, ColorUtil.fade(m.farbe(), sicht));
            z.text(m.text(), x + 9.0F, y + schub + 3.0F, ColorUtil.fade(-854529, sicht), true);
            y += 17.0F;
         }
      }
   }
}
