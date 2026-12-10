package net.glowcube.client.agent;

public record AgentWerte(double tempo, double abbauTempo, boolean xray, int xrayChunks, boolean leuchten, int zahl) {
   public static final AgentWerte STANDARD = new AgentWerte(1.0, 1.0, true, 3, false, 0);

   public String alsText() {
      return this.tempo + ";" + this.abbauTempo + ";" + this.xray + ";" + this.xrayChunks + ";" + this.leuchten + ";" + this.zahl;
   }
}
