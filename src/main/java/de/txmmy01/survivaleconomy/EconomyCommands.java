package de.txmmy01.survivaleconomy;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

public final class EconomyCommands {
    private EconomyCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, environment) -> {
            if (EconomyConfig.enabled("balance")) dispatcher.register(Commands.literal("balance")
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    context.getSource().sendSuccess(() -> Component.literal("Kontostand: " + EconomyManager.balance(player.getUUID()) + " " + EconomyConfig.currencyName()), false);
                    return 1;
                }));
            if (EconomyConfig.enabled("pay")) dispatcher.register(Commands.literal("pay")
                .then(Commands.argument("spieler", EntityArgument.player())
                .then(Commands.argument("betrag", LongArgumentType.longArg(1))
                .executes(context -> {
                    ServerPlayer sender = context.getSource().getPlayerOrException();
                    ServerPlayer target = EntityArgument.getPlayer(context, "spieler");
                    long amount = LongArgumentType.getLong(context, "betrag");
                    if (!EconomyManager.transfer(sender.getUUID(), target.getUUID(), amount)) {
                        context.getSource().sendFailure(Component.literal("Überweisung fehlgeschlagen: Guthaben prüfen."));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.literal(amount + " " + EconomyConfig.currencyName() + " an " + target.getName().getString() + " überwiesen."), false);
                    target.sendSystemMessage(Component.literal("Du hast " + amount + " " + EconomyConfig.currencyName() + " erhalten."));
                    return 1;
                }))));
            if (EconomyConfig.enabled("shop")) dispatcher.register(Commands.literal("shop")
                .executes(context -> {
                    ShopMenu.open(context.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("reload").requires(source -> source.hasPermission(2)).executes(context -> {
                    EconomyConfig.reload();
                    context.getSource().sendSuccess(() -> Component.literal("Economy-Konfiguration neu geladen."), true);
                    return 1;
                })));
            if (EconomyConfig.enabled("sell")) dispatcher.register(Commands.literal("sell")
                .executes(context -> sell(context.getSource().getPlayerOrException())));
            if (EconomyConfig.enabled("admin")) dispatcher.register(Commands.literal("eco").requires(source -> source.hasPermission(2))
                .then(Commands.literal("give").then(Commands.argument("spieler", EntityArgument.player()).then(Commands.argument("betrag", LongArgumentType.longArg(1)).executes(context -> admin(context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "spieler"), LongArgumentType.getLong(context, "betrag"), "give")))))
                .then(Commands.literal("take").then(Commands.argument("spieler", EntityArgument.player()).then(Commands.argument("betrag", LongArgumentType.longArg(1)).executes(context -> admin(context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "spieler"), LongArgumentType.getLong(context, "betrag"), "take")))))
                .then(Commands.literal("set").then(Commands.argument("spieler", EntityArgument.player()).then(Commands.argument("betrag", LongArgumentType.longArg(0)).executes(context -> admin(context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "spieler"), LongArgumentType.getLong(context, "betrag"), "set"))))));
        });
    }

    private static int admin(ServerPlayer source, ServerPlayer target, long amount, String operation) {
        boolean success = switch (operation) {
            case "give" -> EconomyManager.deposit(target.getUUID(), amount);
            case "take" -> EconomyManager.withdraw(target.getUUID(), amount);
            default -> { EconomyManager.set(target.getUUID(), amount); yield true; }
        };
        if (!success) {
            source.sendSystemMessage(Component.literal("Aktion fehlgeschlagen."));
            return 0;
        }
        source.sendSystemMessage(Component.literal("Kontostand von " + target.getName().getString() + " aktualisiert."));
        target.sendSystemMessage(Component.literal("Dein Kontostand wurde angepasst."));
        return 1;
    }

    private static int sell(ServerPlayer player) {
        Map<String, Object> sellSection = EconomyConfig.section(EconomyConfig.sell(), "sell");
        if (Boolean.FALSE.equals(sellSection.get("enabled"))) {
            player.sendSystemMessage(Component.literal("Verkaufen ist deaktiviert."));
            return 0;
        }
        Map<String, Object> items = EconomyConfig.section(sellSection, "items");
        var inventory = player.getInventory();
        Map<Integer, Integer> removals = new java.util.LinkedHashMap<>();
        long total = 0;
        long sold = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            Object raw = items.get(id);
            if (!(raw instanceof Map<?, ?> config) || Boolean.FALSE.equals(config.get("enabled"))) continue;
            long price = EconomyConfig.number(config.get("price"), -1);
            if (price < 0) continue;
            try {
                total = Math.addExact(total, Math.multiplyExact(price, stack.getCount()));
                sold = Math.addExact(sold, stack.getCount());
                removals.put(slot, stack.getCount());
            } catch (ArithmeticException exception) {
                player.sendSystemMessage(Component.literal("Verkauf abgebrochen: Betrag zu hoch."));
                return 0;
            }
        }
        if (sold == 0) {
            player.sendSystemMessage(Component.literal(EconomyConfig.message("sell_empty", "Du hast keine verkaufbaren Items im Inventar.")));
            return 0;
        }
        if (!EconomyManager.deposit(player.getUUID(), total)) {
            player.sendSystemMessage(Component.literal("Verkauf fehlgeschlagen: Kontostand wäre zu hoch."));
            return 0;
        }
        removals.forEach((slot, count) -> inventory.getItem(slot).shrink(count));
        String message = EconomyConfig.message("sell_success", "Du hast {amount} Items für {total} {currency} verkauft.");
        player.sendSystemMessage(Component.literal(message
            .replace("{amount}", String.valueOf(sold))
            .replace("{total}", String.valueOf(total))
            .replace("{currency}", EconomyConfig.currencyName())));
        return 1;
    }
}
