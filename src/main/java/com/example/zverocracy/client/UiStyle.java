package com.example.zverocracy.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;

public class UiStyle {

    public static boolean useTextureTooltips = false;
    public static String fontOverride = "";

    public static void load() {
        try {
            Path p = FMLPaths.CONFIGDIR.get().resolve("zverocracy_ui.json");
            if (Files.exists(p)) {
                JsonObject o = JsonParser.parseString(new String(Files.readAllBytes(p))).getAsJsonObject();
                if (o.has("textureTooltips")) useTextureTooltips = o.get("textureTooltips").getAsBoolean();
                if (o.has("font")) fontOverride = o.get("font").getAsString();
            }
        } catch (Exception ignored) {
        }
    }
}