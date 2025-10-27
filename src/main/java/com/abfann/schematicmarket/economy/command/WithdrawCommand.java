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
 * Comando /withdraw - Retira dinero de la cuenta bancaria al inventario
 * Sintaxis: /withdraw <cantidad>
 */
public class WithdrawCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {

        dispatcher.register(CommandManager.literal("withdraw")
                .then(CommandManager.argument("amount", IntegerArgumentType.integer(1))
                        .executes(WithdrawCommand::executeWithdraw)
                )
        );
    }

    /**
     * Ejecuta el comando /withdraw
     */
    private static int executeWithdraw(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        // Verificar que sea ejecutado por un jugador
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendError(Text.literal(TranslationManager.translate("commands.schematicmarket.balance.player_only")));
            return 0;
        }

        int amount = IntegerArgumentType.getInteger(context, "amount");

        // Validar cantidad
        if (amount <= 0) {
            player.sendMessage(Text.literal(TranslationManager.translate("commands.schematicmarket.withdraw.invalid_amount")), false);
            return 0;
        }

        // Convertir items a unidades de moneda
        long unitsToWithdraw = CurrencyHelper.itemsToUnits(amount);

        // Verificar que tenga suficiente balance
        EconomyManager economy = EconomyManager.getInstance();
        long currentBalance = economy.getBalance(player.getUuid());

        if (currentBalance < unitsToWithdraw) {
            player.sendMessage(
                    Text.literal(TranslationManager.translate("commands.schematicmarket.withdraw.insufficient_balance", currentBalance)),
                    false
            );
            return 0;
        }

        // Verificar espacio en inventario antes de remover del balance
        if (!CurrencyHelper.addCurrencyToInventory(player.getInventory(), amount)) {
            player.sendMessage(Text.literal(TranslationManager.translate("commands.schematicmarket.withdraw.inventory_full")), false);
            // Si falló, remover lo que se pudo añadir
            CurrencyHelper.removeCurrencyFromInventory(player.getInventory(),
                    CurrencyHelper.countCurrencyInInventory(player.getInventory()));
            return 0;
        }

        // Remover del balance
        economy.removeBalance(player.getUuid(), unitsToWithdraw);
        long newBalance = economy.getBalance(player.getUuid());

        // Mensaje de éxito
        String currencyName = CurrencyHelper.getCurrencyNamePlural();
        player.sendMessage(
                Text.literal(TranslationManager.translate("commands.schematicmarket.withdraw.success",
                        unitsToWithdraw,
                        currencyName,
                        newBalance
                )),
                false
        );

        return 1;
    }
}