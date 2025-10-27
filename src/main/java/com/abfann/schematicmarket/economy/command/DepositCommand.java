package com.abfann.schematicmarket.economy.command;

import com.abfann.schematicmarket.economy.CurrencyHelper;
import com.abfann.schematicmarket.economy.EconomyManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import com.abfann.schematicmarket.util.TranslationManager;

/**
 * Comando /deposit - Deposita items del inventario a la cuenta bancaria
 * Sintaxis: /deposit <cantidad>
 */
public class DepositCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {

        dispatcher.register(CommandManager.literal("deposit")
                .then(CommandManager.argument("amount", IntegerArgumentType.integer(1))
                        .executes(DepositCommand::executeDeposit)
                )
        );
    }

    /**
     * Ejecuta el comando /deposit
     */
    private static int executeDeposit(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        // Verificar que sea ejecutado por un jugador
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendError(Text.literal(TranslationManager.translate("commands.schematicmarket.balance.player_only")));
            return 0;
        }

        int amount = IntegerArgumentType.getInteger(context, "amount");

        // Validar cantidad
        if (amount <= 0) {
            player.sendMessage(Text.literal(TranslationManager.translate("commands.schematicmarket.deposit.invalid_amount")), false);
            return 0;
        }

        // Verificar que el jugador tenga suficientes items en su inventario
        int itemsInInventory = CurrencyHelper.countCurrencyInInventory(player.getInventory());
        if (itemsInInventory < amount) {
            String currencyName = CurrencyHelper.getCurrencyNamePlural();
            player.sendMessage(
                    Text.literal(TranslationManager.translate("commands.schematicmarket.deposit.no_items", currencyName)),
                    false
            );
            return 0;
        }

        // Convertir items a unidades de moneda
        long unitsToDeposit = CurrencyHelper.itemsToUnits(amount);

        // Verificar límite máximo
        EconomyManager economy = EconomyManager.getInstance();
        long currentBalance = economy.getBalance(player.getUuid());
        long maxBalance = economy.getMaxBalance();

        if (currentBalance + unitsToDeposit > maxBalance) {
            player.sendMessage(
                    Text.literal(TranslationManager.translate("commands.schematicmarket.deposit.max_reached", maxBalance)),
                    false
            );
            return 0;
        }

        // Remover items del inventario
        if (!CurrencyHelper.removeCurrencyFromInventory(player.getInventory(), amount)) {
            player.sendMessage(
                    Text.literal(TranslationManager.translate("commands.schematicmarket.deposit.no_items",
                            CurrencyHelper.getCurrencyNamePlural())),
                    false
            );
            return 0;
        }

        // Añadir al balance
        economy.addBalance(player.getUuid(), unitsToDeposit);
        long newBalance = economy.getBalance(player.getUuid());

        // Mensaje de éxito
        String currencyName = CurrencyHelper.getCurrencyNamePlural();
        player.sendMessage(
                Text.literal(TranslationManager.translate("commands.schematicmarket.deposit.success",
                        unitsToDeposit,
                        currencyName,
                        newBalance
                )),
                false
        );

        return 1;
    }
}