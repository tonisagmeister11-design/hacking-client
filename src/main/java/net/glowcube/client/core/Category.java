package net.glowcube.client.core;

public enum Category {
   COMBAT("Combat", "⚔", -41107, Category.Bereich.HACKS),
   MOVEMENT("Movement", "➤", -12848940, Category.Bereich.HACKS),
   RENDER("Render", "◆", -6591489, Category.Bereich.HACKS),
   PLAYER("Player", "☗", -10493023, Category.Bereich.HACKS),
   WORLD("World", "⛰", -15043, Category.Bereich.HACKS),
   EXPLOIT("Exploits", "⚡", -34059, Category.Bereich.HACKS),
   MISC("Misc", "⚙", -8403713, Category.Bereich.HACKS),
   PERFORMANCE("Performance", "✦", -4784325, Category.Bereich.KEIN_HACK),
   PVP_HUD("PvP-HUD", "⚔", -34182, Category.Bereich.KEIN_HACK),
   HUD("Info-HUD", "▣", -8403713, Category.Bereich.KEIN_HACK),
   OPTIK("Optik", "◉", -24737, Category.Bereich.KEIN_HACK),
   AGENT("Agent", "☺", -10496001, Category.Bereich.KEIN_HACK),
   KARTE("Karte", "⌖", -9707382, Category.Bereich.KEIN_HACK),
   WERKZEUG("Werkzeuge", "⚒", -2047125, Category.Bereich.KEIN_HACK),
   EXTRAS("Extras", "❄", -11160065, Category.Bereich.KEIN_HACK);

   private final String label;
   private final String icon;
   private final int color;
   private final Category.Bereich bereich;

   private Category(String label, String icon, int color, Category.Bereich bereich) {
      this.label = label;
      this.icon = icon;
      this.color = color;
      this.bereich = bereich;
   }

   public int color() {
      return this.color;
   }

   public String label() {
      return this.label;
   }

   public String icon() {
      return this.icon;
   }

   public Category.Bereich bereich() {
      return this.bereich;
   }

   public static enum Bereich {
      HACKS("Hacks", -41107),
      KEIN_HACK("Kein Hack", -10493023);

      private final String label;
      private final int color;

      private Bereich(String label, int color) {
         this.label = label;
         this.color = color;
      }

      public String label() {
         return this.label;
      }

      public int color() {
         return this.color;
      }
   }
}
