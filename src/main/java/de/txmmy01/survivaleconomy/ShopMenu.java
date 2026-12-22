package de.txmmy01.survivaleconomy;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

public final class ShopMenu extends ChestMenu {
    private final Map<Integer, CategoryEntry> categories;
    private final Map<Integer, ItemEntry> items;
    private final boolean categoryView;

    private ShopMenu(int id, Inventory inventory, SimpleContainer container, Map<Integer, CategoryEntry> categories, Map<Integer, ItemEntry> items, boolean categoryView) {
        super(MenuType.GENERIC_9x3, id, inventory, container, 3);
        this.categories = categories;
        this.items = items;
        this.categoryView = categoryView;
    }

    public static void open(ServerPlayer player) {
        Map<String, Object> configuredCategories = EconomyConfig.section(EconomyConfig.shop(), "categories");
        SimpleContainer container = new SimpleContainer(27);
        Map<Integer, CategoryEntry> categoryEntries = new HashMap<>();
        int nextSlot = 0;
        for (Map.Entry<String, Object> configured : configuredCategories.entrySet()) {
            if (!(configured.getValue() instanceof Map<?, ?> category)) continue;
            Object iconValue = category.get("icon");
            String iconId = iconValue == null ? "minecraft:chest" : String.valueOf(iconValue);
            Item icon = resolveItem(iconId);
            int slot = category.get("slot") instanceof Number number ? number.intValue() : nextSlot;
            if (slot < 0 || slot >= 27 || categoryEntries.containsKey(slot)) slot = nextSlot;
            if (slot >= 27) break;
            Object nameValue = category.get("name");
            String name = nameValue == null ? configured.getKey() : String.valueOf(nameValue);
            ItemStack display = new ItemStack(icon);
            display.set(DataComponents.CUSTOM_NAME, Component.literal(name));
            container.setItem(slot, display);
            categoryEntries.put(slot, new CategoryEntry(configured.getKey(), category));
            nextSlot = Math.max(nextSlot + 1, slot + 1);
        }
        openMenu(player, container, categoryEntries, Map.of(), false, String.valueOf(EconomyConfig.section(EconomyConfig.shop(), "shop").getOrDefault("title", "Shop")));
    }

    private static void openCategory(ServerPlayer player, CategoryEntry selected) {
        Object rawItems = selected.data().get("items");
        if (!(rawItems instanceof Map<?, ?> configuredItems)) return;
        SimpleContainer container = new SimpleContainer(27);
        Map<Integer, ItemEntry> itemEntries = new HashMap<>();
        int nextSlot = 0;
        for (Map.Entry<?, ?> configured : configuredItems.entrySet()) {
            if (!(configured.getValue() instanceof Map<?, ?> data)) continue;
            Item item = resolveItem(String.valueOf(configured.getKey()));
            if (item == Items.AIR) continue;
            long price = EconomyConfig.number(data.get("price"), -1);
            if (price < 0) continue;
            int slot = data.get("slot") instanceof Number number ? number.intValue() : nextSlot;
            if (slot < 0 || slot >= 27 || itemEntries.containsKey(slot) || slot == 26) slot = nextSlot;
            if (slot >= 26) break;
            ItemStack display = new ItemStack(item);
            display.set(DataComponents.CUSTOM_NAME, Component.literal(item.getName(display).getString() + " - " + price + " " + EconomyConfig.currencyName()));
            container.setItem(slot, display);
            itemEntries.put(slot, new ItemEntry(item, price));
            nextSlot = Math.max(nextSlot + 1, slot + 1);
        }
        ItemStack back = new ItemStack(Items.ARROW);
        back.set(DataComponents.CUSTOM_NAME, Component.literal("Zurück"));
        container.setItem(26, back);
        Object titleValue = selected.data().get("name");
        String title = titleValue == null ? selected.id() : String.valueOf(titleValue);
        openMenu(player, container, Map.of(), itemEntries, true, title);
    }

    private static void openMenu(ServerPlayer player, SimpleContainer container, Map<Integer, CategoryEntry> categories, Map<Integer, ItemEntry> items, boolean categoryView, String title) {
        player.openMenu(new SimpleMenuProvider(
            (id, inventory, owner) -> new ShopMenu(id, inventory, container, categories, items, categoryView),
            Component.literal(title)
        ));
    }

    private static Item resolveItem(String id) {
        try {
            Item item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElse(Items.AIR);
            return item == null ? Items.AIR : item;
        } catch (RuntimeException exception) {
            return Items.AIR;
        }
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput input, Player player) {
        if (slotIndex < 0 || slotIndex >= 27) {
            super.clicked(slotIndex, buttonNum, input, player);
            return;
        }
        if (input != ContainerInput.PICKUP || (buttonNum != 0 && buttonNum != 1) || !(player instanceof ServerPlayer serverPlayer)) return;
        if (categoryView && slotIndex == 26) {
            open(serverPlayer);
            return;
        }
        if (!categoryView) {
            CategoryEntry category = categories.get(slotIndex);
            if (category != null) openCategory(serverPlayer, category);
            return;
        }
        ItemEntry entry = items.get(slotIndex);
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

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }

    private record CategoryEntry(String id, Map<?, ?> data) {}
    private record ItemEntry(Item item, long price) {}
}
