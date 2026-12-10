package net.glowcube.client.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.Locale;

public final class NumberSetting extends Setting {
   private final double min;
   private final double max;
   private final double step;
   private double value;

   public NumberSetting(String name, String description, double value, double min, double max, double step) {
      super(name, description);
      this.min = min;
      this.max = max;
      this.step = step;
      this.value = value;
   }

   public double get() {
      return this.value;
   }

   public float getFloat() {
      return (float)this.value;
   }

   public int getInt() {
      return (int)Math.round(this.value);
   }

   public void set(double raw) {
      double clamped = Math.max(this.min, Math.min(this.max, raw));
      this.value = Math.round(clamped / this.step) * this.step;
   }

   public double ratio() {
      return this.max - this.min == 0.0 ? 0.0 : (this.value - this.min) / (this.max - this.min);
   }

   public void setRatio(double ratio) {
      this.set(this.min + (this.max - this.min) * Math.max(0.0, Math.min(1.0, ratio)));
   }

   public String display() {
      return this.step >= 1.0 ? String.valueOf(this.getInt()) : String.format(Locale.ROOT, "%.2f", this.value);
   }

   @Override
   public JsonElement save() {
      return new JsonPrimitive(this.value);
   }

   @Override
   public void load(JsonElement json) {
      if (json != null && json.isJsonPrimitive()) {
         this.set(json.getAsDouble());
      }
   }
}
