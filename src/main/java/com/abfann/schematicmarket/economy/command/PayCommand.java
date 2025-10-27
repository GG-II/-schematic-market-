package com.abfann.schematicmarket.economy.command;

import com.abfann.schematicmarket.economy.CurrencyHelper;
import com.abfann.schematicmarket.economy.EconomyManager;
import com.abfann.schematicmarket.util.TranslationManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

/**
 * Comando /pay - Transfiere dinero a otro jugador
 * Sintaxis: /pay <jugador> <cantidad>
 */
public class PayCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {

        dispatcher.register(CommandManager.literal("pay")
                .then(CommandManager.argument("player", EntityArgumentType.player())
                        .then(CommandManager.argument("amount", LongArgumentType.longArg(1))
                                .executes(PayCommand::executePay)
                        )
                )
        );
    }

    /**
     * Ejecuta el comando /pay
     */
    private static int executePay(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();

        // Verificar que sea ejecutado por un jugador
        if (!(source.getEntity() instanceof ServerPlayerEntity sender)) {
            source.sendError(Text.literal(TranslationManager.translate("commands.schematicmarket.balance.player_only")));
            return 0;
        }

        ServerPlayerEntity receiver = EntityArgumentType.getPlayer(context, "player");
        long amount = LongArgumentType.getLong(context, "amount");

        // Validar cantidad
        if (amount <= 0) {
            sender.sendMessage(Text.literal(TranslationManager.translate("commands.schematicmarket.pay.invalid_amount")), false);
            return 0;
        }

        // No puede pagarse a sí mismo
        if (sender.getUuid().equals(receiver.getUuid())) {
            sender.sendMessage(Text.literal(TranslationManager.translate("commands.schematicmarket.pay.self_payment")), false);
            return 0;
        }

        // Verificar que tenga suficiente balance
        EconomyManager economy = EconomyManager.getInstance();
        long senderBalance = economy.getBalance(sender.getUuid());

        if (senderBalance < amount) {
            sender.sendMessage(
                    Text.literal(TranslationManager.translate("commands.schematicmarket.pay.insufficient_balance", senderBalance)),
                    false
            );
            return 0;
        }

        // Realizar la transferencia
        if (economy.transferBalance(sender.getUuid(), receiver.getUuid(), amount)) {
            String currencyName = CurrencyHelper.getCurrencyNamePlural();

            // Mensaje al que envía
            sender.sendMessage(
                    Text.literal(TranslationManager.translate("commands.schematicmarket.pay.success",
                            amount,
                            currencyName,
                            receiver.getName().getString()
                    )),
                    false
            );

            // Mensaje al que recibe
            receiver.sendMessage(
                    Text.literal(TranslationManager.translate("commands.schematicmarket.pay.received",
                            amount,
                            currencyName,
                            sender.getName().getString()
                    )),
                    false
            );

            return 1;
        }

        return 0;
    }
}