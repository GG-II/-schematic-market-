package com.abfann.schematicmarket.economy.command;

import com.abfann.schematicmarket.economy.CurrencyHelper;
import com.abfann.schematicmarket.economy.EconomyManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import com.abfann.schematicmarket.util.TranslationManager;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.argument.EntityArgumentType;

/**
 * Comando /balance - Permite a los jugadores ver su saldo
 * Sintaxis: /balance
 */
public class BalanceCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {

        dispatcher.register(CommandManager.literal("balance")
                // /balance (sin argumentos) - Ver tu propio balance
                .executes(BalanceCommand::executeBalance)
                // /balance <jugador> - Ver balance de otro jugador (requiere OP)
                .then(CommandManager.argument("player", EntityArgumentType.player())
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(BalanceCommand::executeBalanceOther)
                )
        );
    }

    /**
     * Ejecuta el comando /balance para el jugador
     */
    private static int executeBalance(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        // Verificar que sea ejecutado por un jugador
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendError(Text.translatable("commands.schematicmarket.balance.player_only"));
            return 0;
        }

        // Obtener el balance del jugador
        long balance = EconomyManager.getInstance().getBalance(player.getUuid());
        String currencyName = CurrencyHelper.getCurrencyNamePlural();

        // Enviar mensaje al jugador usando traducción del servidor
        String message = TranslationManager.translate(
                "commands.schematicmarket.balance.success",
                balance,
                currencyName
        );
        player.sendMessage(Text.literal(message), false);

        return 1;
    }

    /**
     * Ejecuta el comando /balance <jugador> (admin)
     */
    private static int executeBalanceOther(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");

        // Obtener el balance del jugador objetivo
        long balance = EconomyManager.getInstance().getBalance(target.getUuid());
        String currencyName = CurrencyHelper.getCurrencyNamePlural();

        // Enviar mensaje al admin
        source.sendFeedback(
                () -> Text.literal(TranslationManager.translate("commands.schematicmarket.admin.balance.other",
                        target.getName().getString(),
                        balance,
                        currencyName
                )),
                false
        );

        return 1;
    }
}