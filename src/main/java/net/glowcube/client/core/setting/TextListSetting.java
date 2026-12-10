package net.glowcube.client.core.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class TextListSetting extends Setting {
   private final List<String> werte = new ArrayList<>();

   public TextListSetting(String name, String description, String... defaults) {
      super(name, description);
      this.werte.addAll(Arrays.asList(defaults));
   }

   public List<String> werte() {
      return this.werte;
   }

   public void add(String text) {
      String sauber = text.trim();
      if (!sauber.isEmpty()) {
         this.werte.add(sauber);
      }
   }

   public void remove(int index) {
      if (index >= 0 && index < this.werte.size()) {
         this.werte.remove(index);
      }
   }

   public int size() {
      return this.werte.size();
   }

   @Override
   public JsonElement save() {
      JsonArray array = new JsonArray();

      for (String wert : this.werte) {
         array.add(wert);
      }

      return array;
   }

   @Override
   public void load(JsonElement json) {
      if (json != null && json.isJsonArray()) {
         this.werte.clear();

         for (JsonElement element : json.getAsJsonArray()) {
            this.werte.add(element.getAsString());
         }
      }
   }
}
