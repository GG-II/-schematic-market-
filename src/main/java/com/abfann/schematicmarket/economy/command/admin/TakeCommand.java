package com.abfann.schematicmarket.economy.command.admin;

import com.abfann.schematicmarket.economy.CurrencyHelper;
import com.abfann.schematicmarket.economy.EconomyManager;
import com.abfann.schematicmarket.util.TranslationManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * Comando /take - Quita dinero de la cuenta de un jugador (Admin)
 * Sintaxis: /take <jugador> <cantidad>
 */
public class TakeCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {

        dispatcher.register(CommandManager.literal("take")
                .requires(source -> source.hasPermissionLevel(2)) // Requiere nivel de OP
                .then(CommandManager.argument("player", EntityArgumentType.player())
                        .then(CommandManager.argument("amount", LongArgumentType.longArg(0))
                                .executes(TakeCommand::executeTake)
                        )
                )
        );
    }

    /**
     * Ejecuta el comando /take
     */
    private static int executeTake(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
        long amount = LongArgumentType.getLong(context, "amount");

        // Validar cantidad
        if (amount < 0) {
            source.sendError(Text.literal(TranslationManager.translate("commands.schematicmarket.deposit.invalid_amount")));
            return 0;
        }

        // Quitar dinero al jugador (puede quedar en negativo, el admin decide)
        EconomyManager economy = EconomyManager.getInstance();
        long currentBalance = economy.getBalance(target.getUuid());
        long newBalance = Math.max(0, currentBalance - amount);
        economy.setBalance(target.getUuid(), newBalance);

        String currencyName = CurrencyHelper.getCurrencyNamePlural();

        // Mensaje al admin
        source.sendFeedback(
                () -> Text.literal(TranslationManager.translate("commands.schematicmarket.admin.take.success",
                        amount,
                        currencyName,
                        target.getName().getString()
                )),
                true
        );

        // Mensaje al jugador
        target.sendMessage(
                Text.literal("§c✗ An admin removed §f" + amount + "§c " + currencyName + " from your account"),
                false
        );

        return 1;
    }
}