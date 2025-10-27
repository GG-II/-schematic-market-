package com.abfann.schematicmarket.economy;

import com.abfann.schematicmarket.SchematicMarket;
import com.abfann.schematicmarket.economy.config.EconomyConfig;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Helper para manejar la moneda del sistema económico
 */
public class CurrencyHelper {

    /**
     * Obtiene el Item configurado como moneda
     */
    public static Item getCurrencyItem() {
        EconomyConfig config = EconomyConfig.getInstance();
        if (config == null) {
            return net.minecraft.item.Items.EMERALD; // Default
        }

        Identifier itemId = Identifier.tryParse(config.currencyItem);
        if (itemId != null && Registries.ITEM.containsId(itemId)) {
            return Registries.ITEM.get(itemId);
        }

        SchematicMarket.LOGGER.warn("Invalid currency item '{}', using emerald", config.currencyItem);
        return net.minecraft.item.Items.EMERALD;
    }

    /**
     * Obtiene el nombre de la moneda para mostrar
     */
    public static String getCurrencyName() {
        return getCurrencyItem().getName().getString();
    }

    /**
     * Obtiene el nombre de la moneda en plural
     */
    public static String getCurrencyNamePlural() {
        String name = getCurrencyName();
        // Simple pluralización en inglés
        if (name.endsWith("s") || name.endsWith("x") || name.endsWith("z")) {
            return name + "es";
        }
        return name + "s";
    }

    /**
     * Cuenta cuántos items de moneda tiene el jugador en su inventario
     */
    public static int countCurrencyInInventory(PlayerInventory inventory) {
        Item currencyItem = getCurrencyItem();
        int count = 0;

        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.getItem() == currencyItem) {
                count += stack.getCount();
            }
        }

        return count;
    }

    /**
     * Remueve items de moneda del inventario del jugador
     * @return true si se removieron exitosamente
     */
    public static boolean removeCurrencyFromInventory(PlayerInventory inventory, int amount) {
        Item currencyItem = getCurrencyItem();
        int remaining = amount;

        // Primera pasada: verificar que tiene suficiente
        if (countCurrencyInInventory(inventory) < amount) {
            return false;
        }

        // Segunda pasada: remover items
        for (int i = 0; i < inventory.size() && remaining > 0; i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.getItem() == currencyItem) {
                int toRemove = Math.min(remaining, stack.getCount());
                stack.decrement(toRemove);
                remaining -= toRemove;
            }
        }

        return remaining == 0;
    }

    /**
     * Añade items de moneda al inventario del jugador
     * @return true si se añadieron exitosamente (había espacio)
     */
    public static boolean addCurrencyToInventory(PlayerInventory inventory, int amount) {
        Item currencyItem = getCurrencyItem();
        int remaining = amount;

        // Intentar stackear en slots existentes primero
        for (int i = 0; i < inventory.size() && remaining > 0; i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.getItem() == currencyItem) {
                int maxCount = stack.getMaxCount();
                int currentCount = stack.getCount();
                int canAdd = maxCount - currentCount;

                if (canAdd > 0) {
                    int toAdd = Math.min(remaining, canAdd);
                    stack.increment(toAdd);
                    remaining -= toAdd;
                }
            }
        }

        // Crear nuevos stacks si es necesario
        while (remaining > 0) {
            int slotIndex = inventory.getEmptySlot();
            if (slotIndex == -1) {
                // No hay espacio en el inventario
                return false;
            }

            int stackSize = Math.min(remaining, currencyItem.getMaxCount());
            ItemStack newStack = new ItemStack(currencyItem, stackSize);
            inventory.setStack(slotIndex, newStack);
            remaining -= stackSize;
        }

        return true;
    }

    /**
     * Convierte unidades de moneda a items
     * Basado en el config itemsPerUnit
     */
    public static int unitsToItems(long units) {
        EconomyConfig config = EconomyConfig.getInstance();
        if (config == null) return (int) units;

        return (int) (units * config.itemsPerUnit);
    }

    /**
     * Convierte items a unidades de moneda
     * Basado en el config itemsPerUnit
     */
    public static long itemsToUnits(int items) {
        EconomyConfig config = EconomyConfig.getInstance();
        if (config == null) return items;

        return items / config.itemsPerUnit;
    }
}