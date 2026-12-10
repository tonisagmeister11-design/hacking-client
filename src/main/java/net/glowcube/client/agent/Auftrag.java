package net.glowcube.client.agent;

public enum Auftrag {
   ERZ("Erz-Agent"),
   STEIN("Stein-Agent"),
   HOLZ("Holz-Agent"),
   WAECHTER("Guardian-Agent"),
   BAUMEISTER("Builder-Agent"),
   BAUER("Farm-Agent"),
   TUNNEL("Tunnel-Agent"),
   JAEGER("Jaeger-Agent");

   private final String name;

   private Auftrag(String name) {
      this.name = name;
   }

   public String anzeigename() {
      return this.name;
   }

   public boolean baut() {
      return this == ERZ || this == STEIN || this == HOLZ;
   }

   public boolean sammelt() {
      return this != WAECHTER && this != BAUMEISTER;
   }

   public boolean beimSpieler() {
      return this == WAECHTER || this == JAEGER;
   }
}
