package com.abfann.schematicmarket;

import com.abfann.schematicmarket.economy.EconomyManager;
import com.abfann.schematicmarket.economy.command.BalanceCommand;
import com.abfann.schematicmarket.economy.command.DepositCommand;
import com.abfann.schematicmarket.economy.command.WithdrawCommand;
import com.abfann.schematicmarket.economy.command.PayCommand;
import com.abfann.schematicmarket.economy.command.admin.GiftCommand;
import com.abfann.schematicmarket.economy.command.admin.TakeCommand;
import com.abfann.schematicmarket.economy.command.admin.BalanceSetCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.abfann.schematicmarket.util.TranslationManager;

public class SchematicMarket implements ModInitializer {
	public static final String MOD_ID = "schematicmarket";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Initializing Schematic Market...");

		// Inicializar sistema de traducciones
		TranslationManager.initialize();

		// Inicializar el sistema de economía cuando el servidor inicie
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			EconomyManager.getInstance().initialize(server);
		});

		// Registrar comandos
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			// Comandos de jugador
			BalanceCommand.register(dispatcher, registryAccess, environment);
			DepositCommand.register(dispatcher, registryAccess, environment);
			WithdrawCommand.register(dispatcher, registryAccess, environment);
			PayCommand.register(dispatcher, registryAccess, environment);

			// Comandos de admin
			GiftCommand.register(dispatcher, registryAccess, environment);
			TakeCommand.register(dispatcher, registryAccess, environment);
			BalanceSetCommand.register(dispatcher, registryAccess, environment);
		});

		LOGGER.info("Schematic Market initialized successfully!");
	}
}