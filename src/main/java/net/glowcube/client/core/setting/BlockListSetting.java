package net.glowcube.client.core.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public final class BlockListSetting extends Setting {
   private boolean wesen;
   private final Set<String> ids = new LinkedHashSet<>();

   public BlockListSetting(String name, String description, String... defaults) {
      super(name, description);

      for (String id : defaults) {
         this.ids.add(normalise(id));
      }
   }

   public BlockListSetting fuerWesen() {
      this.wesen = true;
      return this;
   }

   public boolean istWesen() {
      return this.wesen;
   }

   private static String normalise(String id) {
      String trimmed = id.trim().toLowerCase(Locale.ROOT);
      return trimmed.contains(":") ? trimmed : "minecraft:" + trimmed;
   }

   public boolean contains(String id) {
      return this.ids.contains(id);
   }

   public boolean add(String id) {
      return this.ids.add(normalise(id));
   }

   public boolean remove(String id) {
      return this.ids.remove(normalise(id));
   }

   public Set<String> ids() {
      return this.ids;
   }

   public int size() {
      return this.ids.size();
   }

   @Override
   public JsonElement save() {
      JsonArray array = new JsonArray();

      for (String id : this.ids) {
         array.add(id);
      }

      return array;
   }

   @Override
   public void load(JsonElement json) {
      if (json != null && json.isJsonArray()) {
         this.ids.clear();

         for (JsonElement element : json.getAsJsonArray()) {
            this.ids.add(normalise(element.getAsString()));
         }
      }
   }
}
