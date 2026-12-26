package com.github.devcyntrix.deathchest.feature.blacklist;

import com.google.inject.Singleton;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

@Singleton
public class ItemBlacklist implements InventoryHolder {

    public static final ItemStack ADD_ITEM = new ItemStack(Material.EMERALD_BLOCK);

    public static final ItemStack FORCE_ADD_ITEM = new ItemStack(Material.LAPIS_BLOCK);

    public static final ItemStack DENY_ITEM = new ItemStack(Material.RED_STAINED_GLASS_PANE);

    public static final ItemStack NEXT_PAGE = new ItemStack(Material.ARROW);
    public static final ItemStack PREV_PAGE = new ItemStack(Material.ARROW);

    static {
        ItemMeta itemMeta = ADD_ITEM.getItemMeta();
        itemMeta.setDisplayName("§rAdd item");
        ADD_ITEM.setItemMeta(itemMeta);


        itemMeta = FORCE_ADD_ITEM.getItemMeta();
        itemMeta.setDisplayName("§rForce add item");
        itemMeta.setLore(List.of("§7This will remove all items from the blacklist which falls into the scheme."));
        FORCE_ADD_ITEM.setItemMeta(itemMeta);

        itemMeta = DENY_ITEM.getItemMeta();
        itemMeta.setDisplayName("§cItem not found");
        DENY_ITEM.setItemMeta(itemMeta);

        itemMeta = NEXT_PAGE.getItemMeta();
        itemMeta.setDisplayName("§7Next page");
        NEXT_PAGE.setItemMeta(itemMeta);

        itemMeta = PREV_PAGE.getItemMeta();
        itemMeta.setDisplayName("§7Previous page");
        PREV_PAGE.setItemMeta(itemMeta);

    }


    private final ItemBlacklistService blacklistService;
    private final Inventory inventory;

    private int page;

    public ItemBlacklist(ItemBlacklistService blacklistService) {
        this.blacklistService = blacklistService;

        this.inventory = Bukkit.createInventory(this, 9 * 6, "Blacklist");
        inventory.setMaxStackSize(1);

        updateInventory();
    }

    private void renderBackground() {
        ItemStack stack = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        {
            ItemMeta itemMeta = stack.getItemMeta();
            itemMeta.setDisplayName("§r");
            stack.setItemMeta(itemMeta);
        }
        for (int i = 0; i < inventory.getSize(); i++) {
            inventory.setItem(i, stack);
        }
    }

    public boolean isValidItem(ItemStack stack) {
        return stack != null && !stack.getType().isAir() && blacklistService.getItems().stream()
                .noneMatch(stack1 -> compareItem(stack1, stack));
    }

    /**
     * Compares the lower item with the higher item. The lower item matches if it has all properties of the higher item.
     */
    public boolean compareItem(ItemStack higher, ItemStack lower) {
        if (higher.getType() != lower.getType())
            return false;

        ItemMeta expected = higher.getItemMeta();
        if (expected == null)
            return true;
        ItemMeta actual = lower.getItemMeta();
        if (actual == null)
            return false;

        if (expected.hasDisplayName() && !(actual.hasDisplayName() && Objects.equals(expected.getDisplayName(), actual.getDisplayName())))
            return false;
        if (expected.hasLore() && !(actual.hasLore() && Objects.equals(expected.getLore(), actual.getLore())))
            return false;
        if (expected.hasCustomModelData() && !(actual.hasCustomModelData() && expected.getCustomModelData() == actual.getCustomModelData()))
            return false;
        if (expected.hasAttributeModifiers() && !(actual.hasAttributeModifiers() && Objects.equals(expected.getAttributeModifiers(), actual.getAttributeModifiers())))
            return false;
        return !expected.isUnbreakable() || actual.isUnbreakable();
    }

    public void updateInventory() {
        renderBackground();

        inventory.clear(inventory.getSize() - 5);
        inventory.setItem(inventory.getSize() - 3, DENY_ITEM);

        Set<ItemStack> items = blacklistService.getItems();
        items.stream()
                .filter(Objects::nonNull) // check for nonnull if you downgrade the server
                .forEach(stack -> stack.setAmount(1));

        AtomicInteger i = new AtomicInteger();
        items.stream()
                .skip((this.inventory.getSize() - 9L) * page)
                .limit(this.inventory.getSize() - 9L)
                .forEach(stack -> inventory.setItem(i.getAndIncrement(), stack));


        if (items.size() > (this.inventory.getSize() - 9) * (page + 1)) {
            getInventory().setItem(53, NEXT_PAGE);
        }

        if (page > 0) {
            getInventory().setItem(45, PREV_PAGE);
        }

    }

    @NotNull
    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }
}
