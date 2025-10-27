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
 * Comando /gift - Da dinero a un jugador sin necesidad de tener items en el inventario (Admin)
 * Sintaxis: /gift <jugador> <cantidad>
 */
public class GiftCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {

        dispatcher.register(CommandManager.literal("gift")
                .requires(source -> source.hasPermissionLevel(2)) // Requiere nivel de OP
                .then(CommandManager.argument("player", EntityArgumentType.player())
                        .then(CommandManager.argument("amount", LongArgumentType.longArg(0))
                                .executes(GiftCommand::executeGift)
                        )
                )
        );
    }

    /**
     * Ejecuta el comando /gift
     */
    private static int executeGift(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
        long amount = LongArgumentType.getLong(context, "amount");

        // Validar cantidad
        if (amount < 0) {
            source.sendError(Text.literal(TranslationManager.translate("commands.schematicmarket.deposit.invalid_amount")));
            return 0;
        }

        // Dar dinero al jugador
        EconomyManager economy = EconomyManager.getInstance();
        economy.addBalance(target.getUuid(), amount);

        String currencyName = CurrencyHelper.getCurrencyNamePlural();

        // Mensaje al admin
        source.sendFeedback(
                () -> Text.literal(TranslationManager.translate("commands.schematicmarket.admin.gift.success",
                        amount,
                        currencyName,
                        target.getName().getString()
                )),
                true
        );

        // Mensaje al jugador que recibió
        target.sendMessage(
                Text.literal("§a✓ You received §f" + amount + "§a " + currencyName + " from an admin"),
                false
        );

        return 1;
    }
}