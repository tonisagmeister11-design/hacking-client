package net.glowcube.client.gui;

import java.util.HashSet;
import java.util.Set;
import net.glowcube.client.core.Category;
import net.glowcube.client.core.Module;

public final class Fenster {
   public final Category kategorie;
   public float x;
   public float y;
   public boolean eingeklappt;
   public float scroll;
   public final Set<String> offen = new HashSet<>();
   public float hoehe;

   public Fenster(Category kategorie, float x, float y) {
      this.kategorie = kategorie;
      this.x = x;
      this.y = y;
   }

   public boolean istOffen(Module module) {
      return this.offen.contains(module.name());
   }

   public void umschalten(Module module) {
      if (!this.offen.remove(module.name())) {
         this.offen.add(module.name());
      }
   }
}
