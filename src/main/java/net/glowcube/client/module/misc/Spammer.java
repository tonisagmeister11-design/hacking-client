package net.glowcube.client.module.misc;

import java.util.List;
import java.util.Random;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;
import net.glowcube.client.core.setting.BooleanSetting;
import net.glowcube.client.core.setting.NumberSetting;
import net.glowcube.client.core.setting.TextListSetting;

public final class Spammer extends Module {
   private final TextListSetting texte = this.register(new TextListSetting("Nachrichten", "Was reihum geschickt wird", "GlowCube"));
   private final NumberSetting pause = this.register(new NumberSetting("Pause", "Ticks zwischen zwei Nachrichten", 20.0, 0.0, 200.0, 1.0));
   private final BooleanSetting zufaellig = this.register(new BooleanSetting("Zufaellig", "Statt reihum eine zufaellige Nachricht waehlen", false));
   private final BooleanSetting zerlegen = this.register(new BooleanSetting("Zerlegen", "Lange Texte auf mehrere Nachrichten verteilen", false));
   private final NumberSetting zerlegeLaenge = this.register(new NumberSetting("Stueckgroesse", "Ab welcher Laenge zerlegt wird", 256.0, 1.0, 256.0, 1.0));
   private final NumberSetting zerlegePause = this.register(new NumberSetting("Stueckpause", "Ticks zwischen zwei Stuecken", 20.0, 0.0, 200.0, 1.0));
   private final BooleanSetting anhang = this.register(
      new BooleanSetting("Zufallsanhang", "Zufaellige Zeichen anhaengen, um Wiederholungssperren auszuweichen", false)
   );
   private final BooleanSetting grossbuchstaben = this.register(new BooleanSetting("Grossbuchstaben", "Der Anhang darf auch Grossbuchstaben enthalten", true));
   private final NumberSetting anhangLaenge = this.register(new NumberSetting("Anhangslaenge", "Wie viele Zeichen der Anhang hat", 16.0, 1.0, 64.0, 1.0));
   private static final Random ZUFALL = new Random();
   private int index;
   private int uhr;
   private int stueck;
   private String text;

   public Spammer() {
      super("Spammer", "Schickt regelmaessig Chatnachrichten", Category.MISC);
   }

   @Override
   public void onEnable() {
      this.uhr = this.pause.getInt();
      this.index = 0;
      this.stueck = 0;
      this.text = null;
   }

   @Override
   public void onTick() {
      List<String> liste = this.texte.werte();
      if (!liste.isEmpty()) {
         if (this.uhr > 0) {
            this.uhr--;
         } else {
            if (this.text == null) {
               int i;
               if (this.zufaellig.get()) {
                  i = ZUFALL.nextInt(liste.size());
               } else {
                  if (this.index >= liste.size()) {
                     this.index = 0;
                  }

                  i = this.index++;
               }

               this.text = liste.get(i);
               if (this.anhang.get()) {
                  this.text = this.text + " " + zufallsText(this.anhangLaenge.getInt(), this.grossbuchstaben.get());
               }
            }

            if (this.zerlegen.get() && this.text.length() > this.zerlegeLaenge.getInt()) {
               int stuecke = (int)Math.ceil((double)this.text.length() / this.zerlegeLaenge.getInt());
               int von = this.stueck * this.zerlegeLaenge.getInt();
               int bis = Math.min(von + this.zerlegeLaenge.getInt(), this.text.length());
               this.senden(this.text.substring(von, bis));
               this.stueck = (this.stueck + 1) % stuecke;
               this.uhr = this.zerlegePause.getInt();
               if (this.stueck == 0) {
                  this.uhr = this.pause.getInt();
                  this.text = null;
               }
            } else {
               String hinaus = this.text.length() > 256 ? this.text.substring(0, 256) : this.text;
               this.senden(hinaus);
               this.uhr = this.pause.getInt();
               this.text = null;
            }
         }
      }
   }

   private void senden(String nachricht) {
      if (nachricht.startsWith("/")) {
         this.player().connection.sendCommand(nachricht.substring(1));
      } else {
         this.player().connection.sendChat(nachricht);
      }
   }

   private static String zufallsText(int laenge, boolean auchGross) {
      StringBuilder bau = new StringBuilder(laenge);

      for (int i = 0; i < laenge; i++) {
         char c = (char)(97 + ZUFALL.nextInt(26));
         if (auchGross && ZUFALL.nextBoolean()) {
            c = Character.toUpperCase(c);
         }

         bau.append(c);
      }

      return bau.toString();
   }
}
