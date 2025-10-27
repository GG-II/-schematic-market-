package com.abfann.schematicmarket.economy;

import com.abfann.schematicmarket.SchematicMarket;
import com.abfann.schematicmarket.economy.config.EconomyConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Gestiona la economía del servidor: cuentas bancarias, transacciones, y persistencia de datos.
 */
public class EconomyManager {
    private static EconomyManager INSTANCE;
    private final Map<UUID, Long> playerBalances = new HashMap<>();
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private Path dataFile;

    // Configuración (se cargará desde config)
    private long maxBalance = 999999999L;
    private long startingBalance = 0L;

    private EconomyManager() {}

    /**
     * Obtiene la instancia única del EconomyManager
     */
    public static EconomyManager getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new EconomyManager();
        }
        return INSTANCE;
    }

    /**
     * Inicializa el sistema de economía
     */
    public void initialize(MinecraftServer server) {
        // Cargar configuración desde la carpeta config del juego
        EconomyConfig config = EconomyConfig.load();
        this.maxBalance = config.maxBalance;
        this.startingBalance = config.startingBalance;

        // Crear carpeta de datos del mundo para guardar balances de jugadores
// Guardar en el directorio de ejecución del servidor
        Path dataDir = server.getRunDirectory().toPath()
                .resolve("schematicmarket")
                .resolve("data");

        try {
            Files.createDirectories(dataDir);
            dataFile = dataDir.resolve("economy.json");
            loadData();

            SchematicMarket.LOGGER.info("Economy system initialized");
            SchematicMarket.LOGGER.info("Currency: {}", config.getCurrencyName());
            SchematicMarket.LOGGER.info("Max Balance: {}", maxBalance);
            SchematicMarket.LOGGER.info("Starting Balance: {}", startingBalance);
        } catch (IOException e) {
            SchematicMarket.LOGGER.error("Failed to initialize economy system", e);
        }

        // Registrar guardado automático al cerrar el servidor
        ServerLifecycleEvents.SERVER_STOPPING.register(this::saveData);
    }

    /**
     * Obtiene el balance de un jugador
     */
    public long getBalance(UUID playerUuid) {
        return playerBalances.getOrDefault(playerUuid, startingBalance);
    }

    /**
     * Establece el balance de un jugador (para comandos de admin)
     */
    public void setBalance(UUID playerUuid, long amount) {
        if (amount < 0) {
            amount = 0;
        }
        if (amount > maxBalance) {
            amount = maxBalance;
        }
        playerBalances.put(playerUuid, amount);
        saveData(null);
    }

    /**
     * Añade dinero a la cuenta de un jugador
     * @return true si la operación fue exitosa
     */
    public boolean addBalance(UUID playerUuid, long amount) {
        if (amount <= 0) return false;

        long currentBalance = getBalance(playerUuid);
        long newBalance = currentBalance + amount;

        // Verificar límite máximo
        if (newBalance > maxBalance) {
            newBalance = maxBalance;
        }

        playerBalances.put(playerUuid, newBalance);
        saveData(null);
        return true;
    }

    /**
     * Quita dinero de la cuenta de un jugador
     * @return true si la operación fue exitosa (tenía suficiente dinero)
     */
    public boolean removeBalance(UUID playerUuid, long amount) {
        if (amount <= 0) return false;

        long currentBalance = getBalance(playerUuid);

        if (currentBalance < amount) {
            return false; // No tiene suficiente dinero
        }

        long newBalance = currentBalance - amount;
        playerBalances.put(playerUuid, newBalance);
        saveData(null);
        return true;
    }

    /**
     * Transfiere dinero entre dos jugadores
     * @return true si la transferencia fue exitosa
     */
    public boolean transferBalance(UUID fromPlayer, UUID toPlayer, long amount) {
        if (amount <= 0) return false;

        long fromBalance = getBalance(fromPlayer);

        if (fromBalance < amount) {
            return false; // No tiene suficiente dinero
        }

        // Realizar la transferencia
        removeBalance(fromPlayer, amount);
        addBalance(toPlayer, amount);

        return true;
    }

    /**
     * Verifica si un jugador tiene suficiente dinero
     */
    public boolean hasBalance(UUID playerUuid, long amount) {
        return getBalance(playerUuid) >= amount;
    }

    /**
     * Carga los datos de economía desde el archivo
     */
    private void loadData() {
        if (dataFile == null || !Files.exists(dataFile)) {
            SchematicMarket.LOGGER.info("No economy data found, starting fresh");
            return;
        }

        try (Reader reader = Files.newBufferedReader(dataFile)) {
            Type type = new TypeToken<Map<UUID, Long>>(){}.getType();
            Map<UUID, Long> loadedData = gson.fromJson(reader, type);

            if (loadedData != null) {
                playerBalances.clear();
                playerBalances.putAll(loadedData);
                SchematicMarket.LOGGER.info("Loaded economy data for {} players", playerBalances.size());
            }
        } catch (IOException e) {
            SchematicMarket.LOGGER.error("Failed to load economy data", e);
        }
    }

    /**
     * Guarda los datos de economía al archivo
     */
    private void saveData(MinecraftServer server) {
        if (dataFile == null) return;

        try (Writer writer = Files.newBufferedWriter(dataFile)) {
            gson.toJson(playerBalances, writer);
        } catch (IOException e) {
            SchematicMarket.LOGGER.error("Failed to save economy data", e);
        }
    }

    /**
     * Obtiene el balance máximo permitido
     */
    public long getMaxBalance() {
        return maxBalance;
    }

    /**
     * Establece el balance máximo permitido
     */
    public void setMaxBalance(long maxBalance) {
        this.maxBalance = maxBalance;
    }

    /**
     * Obtiene el balance inicial para jugadores nuevos
     */
    public long getStartingBalance() {
        return startingBalance;
    }

    /**
     * Establece el balance inicial para jugadores nuevos
     */
    public void setStartingBalance(long startingBalance) {
        this.startingBalance = startingBalance;
    }
}