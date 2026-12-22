package de.txmmy01.survivaleconomy;

import net.minecraft.core.component.DataComponents;\nimport net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

public final class ShopMenu extends ChestMenu {
    private final Map<Integer, Entry> entries;

    private ShopMenu(int id, Inventory inventory, SimpleContainer container, Map<Integer, Entry> entries) {
        super(MenuType.GENERIC_9x3, id, inventory, container, 3);
        this.entries = entries;
    }

    public static void open(ServerPlayer player) {
        Map<String, Object> categories = EconomyConfig.section(EconomyConfig.shop(), "categories");
        SimpleContainer container = new SimpleContainer(27);
        Map<Integer, Entry> entries = new HashMap<>();
        int nextSlot = 0;
        for (Object categoryValue : categories.values()) {
            if (!(categoryValue instanceof Map<?, ?> category)) continue;
            Object itemValue = category.get("items");
            if (!(itemValue instanceof Map<?, ?> items)) continue;
            for (Map.Entry<?, ?> item : items.entrySet()) {
                if (nextSlot >= 27 || !(item.getValue() instanceof Map<?, ?> data)) break;
                String id = String.valueOf(item.getKey());
                Item registered = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
                if (registered == null || registered == net.minecraft.world.item.Items.AIR) continue;
                long price = EconomyConfig.number(data.get("price"), -1);
                if (price < 0) continue;
                int slot = data.get("slot") instanceof Number number ? number.intValue() : nextSlot;
                if (slot < 0 || slot >= 27 || entries.containsKey(slot)) slot = nextSlot;
                if (slot >= 27) break;
                ItemStack display = new ItemStack(registered);
                display.set(DataComponents.CUSTOM_NAME, Component.literal(registered.getName(display).getString() + " - " + price + " " + EconomyConfig.currencyName()));
                container.setItem(slot, display);
                entries.put(slot, new Entry(registered, price));
                nextSlot = Math.max(nextSlot + 1, slot + 1);
            }
        }
        player.openMenu(new SimpleMenuProvider(
            (id, inventory, owner) -> new ShopMenu(id, inventory, container, entries),
            Component.literal(String.valueOf(EconomyConfig.section(EconomyConfig.shop(), "shop").getOrDefault("title", "Shop")))
        ));
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput input, Player player) {
        if (slotIndex < 0 || slotIndex >= 27) {
            super.clicked(slotIndex, buttonNum, input, player);
            return;
        }
        if (input != ContainerInput.PICKUP || (buttonNum != 0 && buttonNum != 1) || !(player instanceof ServerPlayer serverPlayer)) return;
        Entry entry = entries.get(slotIndex);
        if (entry == null) return;
        if (!EconomyManager.withdraw(serverPlayer.getUUID(), entry.price())) {
            serverPlayer.sendSystemMessage(Component.literal(EconomyConfig.message("not_enough_funds", "Dafür hast du nicht genug Coins.")));
            return;
        }
        ItemStack purchased = new ItemStack(entry.item());
        if (serverPlayer.getInventory().getFreeSlot() < 0 || !serverPlayer.getInventory().add(purchased)) {
            EconomyManager.deposit(serverPlayer.getUUID(), entry.price());
            serverPlayer.sendSystemMessage(Component.literal("Dein Inventar ist voll."));
            return;
        }
        serverPlayer.sendSystemMessage(Component.literal("Gekauft: " + entry.item().getName(purchased).getString() + " für " + entry.price() + " " + EconomyConfig.currencyName()));
        serverPlayer.containerMenu.broadcastChanges();
    }

    private record Entry(Item item, long price) {}
}
