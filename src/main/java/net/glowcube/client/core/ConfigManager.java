package net.glowcube.client.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.glowcube.client.GlowCubeClient;
import net.glowcube.client.core.setting.Setting;
import net.glowcube.client.gui.Layout;

public final class ConfigManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private final ModuleManager modules;
   private final Path file;

   public ConfigManager(ModuleManager modules) {
      this.modules = modules;
      this.file = FabricLoader.getInstance().getConfigDir().resolve("glowcube.json");
   }

   public void save() {
      JsonObject root = new JsonObject();
      root.addProperty("version", "1.0.0");
      JsonObject moduleTree = new JsonObject();

      for (Module module : this.modules.all()) {
         JsonObject entry = new JsonObject();
         entry.addProperty("enabled", module.isEnabled());
         entry.addProperty("key", module.key());
         JsonObject settings = new JsonObject();

         for (Setting setting : module.settings()) {
            settings.add(setting.name(), setting.save());
         }

         entry.add("settings", settings);
         moduleTree.add(module.name(), entry);
      }

      root.add("modules", moduleTree);
      root.add("gui", Layout.speichern());

      try {
         Files.createDirectories(this.file.getParent());
         Files.write(this.file, GSON.toJson(root).getBytes(StandardCharsets.UTF_8));
      } catch (IOException var9) {
         GlowCubeClient.LOGGER.error("Konnte {} nicht schreiben", this.file, var9);
      }
   }

   public void load() {
      if (Files.exists(this.file)) {
         try {
            String text = new String(Files.readAllBytes(this.file), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(text).getAsJsonObject();
            if (root.has("gui")) {
               Layout.laden(root.getAsJsonObject("gui"));
            }

            if (!root.has("modules")) {
               return;
            }

            JsonObject moduleTree = root.getAsJsonObject("modules");

            for (Module module : this.modules.all()) {
               if (moduleTree.has(module.name())) {
                  JsonObject entry = moduleTree.getAsJsonObject(module.name());
                  if (entry.has("key")) {
                     int taste = entry.get("key").getAsInt();
                     // Alte GLFW-Codes aus frueheren Versionen auf SDL-Scancodes umstellen.
                     if (taste == 342) {
                        taste = 226;
                     } else if (taste == 344) {
                        taste = 229;
                     } else if (taste == 85 && module.name().equals("Weltkarte")) {
                        taste = 24;
                     }
                     module.setKey(taste);
                  }

                  if (entry.has("settings")) {
                     JsonObject settings = entry.getAsJsonObject("settings");

                     for (Setting setting : module.settings()) {
                        setting.load(settings.get(setting.name()));
                     }
                  }

                  if (entry.has("enabled") && entry.get("enabled").getAsBoolean()) {
                     module.setEnabledSilently(true);
                  }
               }
            }
         } catch (Exception var10) {
            GlowCubeClient.LOGGER.error("Konnte {} nicht lesen - nehme Standardwerte", this.file, var10);
         }
      }
   }
}
