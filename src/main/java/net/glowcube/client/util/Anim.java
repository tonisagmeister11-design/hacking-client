package net.glowcube.client.util;

public final class Anim {
   private float value;
   private float target;
   private final float speed;
   private long last = System.nanoTime();

   public Anim(float start, float speed) {
      this.value = start;
      this.target = start;
      this.speed = speed;
   }

   public void target(float target) {
      this.target = target;
   }

   public void snap(float value) {
      this.value = value;
      this.target = value;
   }

   public float value() {
      long now = System.nanoTime();
      float delta = (float)(now - this.last) / 1.0E9F;
      this.last = now;
      float factor = 1.0F - (float)Math.exp(-this.speed * Math.min(delta, 0.1F));
      this.value = this.value + (this.target - this.value) * factor;
      if (Math.abs(this.target - this.value) < 0.001F) {
         this.value = this.target;
      }

      return this.value;
   }

   public float target() {
      return this.target;
   }

   public static float easeOut(float t) {
      float p = Math.max(0.0F, Math.min(1.0F, t));
      return 1.0F - (1.0F - p) * (1.0F - p) * (1.0F - p);
   }
}
