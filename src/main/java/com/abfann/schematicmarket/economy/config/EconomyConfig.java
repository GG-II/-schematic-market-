package com.abfann.schematicmarket.economy.config;

import com.abfann.schematicmarket.SchematicMarket;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configuración del sistema de economía
 */
public class EconomyConfig {

    // Configuración de balance
    public long maxBalance = 999999999L; // 999 millones
    public long startingBalance = 0L;    // Saldo inicial

    // Material de pago (item ID)
    public String currencyItem = "minecraft:emerald";

    // Recompensas diarias
    public boolean enableDailyReward = false;
    public long dailyRewardAmount = 10L;
    public DailyRewardType dailyRewardType = DailyRewardType.REAL_TIME; // REAL_TIME o MINECRAFT_TIME

    // Conversión (por si quieres que 1 esmeralda = X unidades de moneda)
    public int itemsPerUnit = 1; // 1 esmeralda = 1 unidad de moneda

    public enum DailyRewardType {
        REAL_TIME,      // Un día real (24 horas)
        MINECRAFT_TIME  // Un día de Minecraft (20 minutos)
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static EconomyConfig INSTANCE;
    private static Path configFile;

    /**
     * Carga la configuración desde el archivo en la carpeta config del juego
     */
    public static EconomyConfig load() {
        try {
            // Obtener la carpeta config del juego
            Path configDir = FabricLoader.getInstance().getConfigDir().resolve("schematicmarket");
            Files.createDirectories(configDir);
            configFile = configDir.resolve("economy_config.json");

            if (Files.exists(configFile)) {
                try (Reader reader = Files.newBufferedReader(configFile)) {
                    INSTANCE = GSON.fromJson(reader, EconomyConfig.class);
                    SchematicMarket.LOGGER.info("Economy config loaded from: {}", configFile);
                }
            } else {
                INSTANCE = new EconomyConfig();
                save();
                SchematicMarket.LOGGER.info("Created default economy config at: {}", configFile);
            }
        } catch (IOException e) {
            SchematicMarket.LOGGER.error("Failed to load economy config", e);
            INSTANCE = new EconomyConfig();
        }

        // Validar configuración
        INSTANCE.validate();

        return INSTANCE;
    }

    /**
     * Guarda la configuración al archivo
     */
    public static void save() {
        if (configFile == null || INSTANCE == null) return;

        try (Writer writer = Files.newBufferedWriter(configFile)) {
            GSON.toJson(INSTANCE, writer);
            SchematicMarket.LOGGER.info("Economy config saved");
        } catch (IOException e) {
            SchematicMarket.LOGGER.error("Failed to save economy config", e);
        }
    }

    /**
     * Obtiene la instancia actual de la configuración
     */
    public static EconomyConfig getInstance() {
        return INSTANCE;
    }

    /**
     * Valida y corrige valores de configuración
     */
    private void validate() {
        // Validar límites
        if (maxBalance < 0) maxBalance = 999999999L;
        if (startingBalance < 0) startingBalance = 0L;
        if (startingBalance > maxBalance) startingBalance = maxBalance;

        // Validar item de moneda
        Identifier itemId = Identifier.tryParse(currencyItem);
        if (itemId == null || !Registries.ITEM.containsId(itemId)) {
            SchematicMarket.LOGGER.warn("Invalid currency item '{}', using emerald", currencyItem);
            currencyItem = "minecraft:emerald";
        }

        // Validar recompensas diarias
        if (dailyRewardAmount < 0) dailyRewardAmount = 0L;
        if (dailyRewardType == null) dailyRewardType = DailyRewardType.REAL_TIME;

        // Validar conversión
        if (itemsPerUnit < 1) itemsPerUnit = 1;
    }

    /**
     * Obtiene el nombre del item de moneda para mostrar
     */
    public String getCurrencyName() {
        Identifier itemId = Identifier.tryParse(currencyItem);
        if (itemId != null && Registries.ITEM.containsId(itemId)) {
            return Registries.ITEM.get(itemId).getName().getString();
        }
        return "Emerald";
    }
}