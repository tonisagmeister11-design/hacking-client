package net.glowcube.client.core.setting;

import com.google.gson.JsonElement;
import java.util.function.BooleanSupplier;

public abstract class Setting {
   private final String name;
   private final String description;
   private BooleanSupplier sichtbar = () -> true;

   protected Setting(String name, String description) {
      this.name = name;
      this.description = description;
   }

   public String name() {
      return this.name;
   }

   public String description() {
      return this.description;
   }

   public <T extends Setting> T sichtbarWenn(BooleanSupplier bedingung) {
      this.sichtbar = bedingung;
      return (T)this;
   }

   public boolean sichtbar() {
      return this.sichtbar.getAsBoolean();
   }

   public abstract JsonElement save();

   public abstract void load(JsonElement var1);
}
