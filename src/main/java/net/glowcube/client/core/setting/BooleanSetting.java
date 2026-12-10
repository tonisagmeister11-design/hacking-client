package net.glowcube.client.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BooleanSetting extends Setting {
   private boolean value;

   public BooleanSetting(String name, String description, boolean value) {
      super(name, description);
      this.value = value;
   }

   public boolean get() {
      return this.value;
   }

   public void set(boolean value) {
      this.value = value;
   }

   public void toggle() {
      this.value = !this.value;
   }

   @Override
   public JsonElement save() {
      return new JsonPrimitive(this.value);
   }

   @Override
   public void load(JsonElement json) {
      if (json != null && json.isJsonPrimitive()) {
         this.value = json.getAsBoolean();
      }
   }
}
