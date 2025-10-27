package com.abfann.schematicmarket.util;

import com.abfann.schematicmarket.SchematicMarket;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Gestiona las traducciones del lado del servidor
 */
public class TranslationManager {
    private static final Map<String, String> translations = new HashMap<>();
    private static boolean initialized = false;

    /**
     * Carga las traducciones desde el archivo de idioma
     */
    public static void initialize() {
        if (initialized) return;

        try {
            // Cargar el archivo en_us.json desde los recursos del mod
            InputStream stream = TranslationManager.class.getResourceAsStream(
                    "/assets/schematicmarket/lang/en_us.json"
            );

            if (stream != null) {
                JsonObject json = new Gson().fromJson(
                        new InputStreamReader(stream, StandardCharsets.UTF_8),
                        JsonObject.class
                );

                // Cargar todas las traducciones en el mapa
                for (String key : json.keySet()) {
                    translations.put(key, json.get(key).getAsString());
                }

                SchematicMarket.LOGGER.info("Loaded {} translations", translations.size());
                initialized = true;
            } else {
                SchematicMarket.LOGGER.warn("Could not find language file");
            }
        } catch (Exception e) {
            SchematicMarket.LOGGER.error("Failed to load translations", e);
        }
    }

    /**
     * Obtiene una traducción y reemplaza los placeholders
     * @param key Clave de traducción (ej: "commands.schematicmarket.balance.success")
     * @param args Argumentos para reemplazar los %s en el texto
     */
    public static String translate(String key, Object... args) {
        String translation = translations.getOrDefault(key, key);

        // Reemplazar placeholders %s con los argumentos
        if (args.length > 0) {
            translation = String.format(translation, args);
        }

        return translation;
    }

    /**
     * Verifica si existe una traducción para una clave
     */
    public static boolean hasTranslation(String key) {
        return translations.containsKey(key);
    }
}