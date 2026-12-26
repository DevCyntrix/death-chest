package com.github.devcyntrix.deathchest.feature.blacklist;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@DisplayName("Item blacklist tests")
public class ItemBlacklistTest {

    private static final int PAGE_SIZE = 45;

    @TempDir
    private Path folder;
    private File file;
    private ItemBlacklistService service;
    private ItemBlacklist blacklist;

    @BeforeEach
    public void setUp() {
        MockBukkit.getOrCreateMock();
        this.file = folder.resolve("blacklist.yml").toFile();
        this.service = new ItemBlacklistService(new ItemBlacklistStore(file));
        this.blacklist = new ItemBlacklist(service);
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    private static ItemStack named(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0)
            meta.setLore(List.of(lore));
        stack.setItemMeta(meta);
        return stack;
    }

    private void addItems(int count) {
        for (int i = 0; i < count; i++) {
            service.addItem(named(Material.STONE, "Item " + i));
        }
        blacklist.updateInventory();
    }

    private Set<String> getVisibleItems() {
        Set<String> names = new HashSet<>();
        Arrays.stream(blacklist.getInventory().getContents())
                .filter(stack -> stack != null && stack.getType() == Material.STONE)
                .forEach(stack -> names.add(stack.getItemMeta().getDisplayName()));
        return names;
    }

    @Test
    @DisplayName("Air is never valid")
    public void air() {
        Assertions.assertFalse(blacklist.isValidItem(null));
        Assertions.assertFalse(blacklist.isValidItem(new ItemStack(Material.AIR)));
    }

    @Test
    @DisplayName("A plain item blocks all items of the type")
    public void plainItem() {
        service.addItem(new ItemStack(Material.DIAMOND_SWORD));

        Assertions.assertFalse(blacklist.isValidItem(new ItemStack(Material.DIAMOND_SWORD)));
        Assertions.assertFalse(blacklist.isValidItem(named(Material.DIAMOND_SWORD, "Excalibur")));
        Assertions.assertTrue(blacklist.isValidItem(new ItemStack(Material.IRON_SWORD)));
    }

    @Test
    @DisplayName("A named item blocks only items with the same name and lore")
    public void namedItem() {
        service.addItem(named(Material.PAPER, "Ticket", "Level 1"));

        Assertions.assertFalse(blacklist.isValidItem(named(Material.PAPER, "Ticket", "Level 1")));
        Assertions.assertTrue(blacklist.isValidItem(named(Material.PAPER, "Ticket", "Level 2")));
        Assertions.assertTrue(blacklist.isValidItem(named(Material.PAPER, "Ticket")));
        Assertions.assertTrue(blacklist.isValidItem(new ItemStack(Material.PAPER)));
    }

    @Test
    @DisplayName("The items are still blocked after a restart")
    public void persistence() throws IOException {
        service.addItem(named(Material.PAPER, "Ticket"));
        service.close();

        ItemBlacklist loaded = new ItemBlacklist(new ItemBlacklistService(new ItemBlacklistStore(file)));
        Assertions.assertFalse(loaded.isValidItem(named(Material.PAPER, "Ticket")));
        Assertions.assertTrue(loaded.isValidItem(new ItemStack(Material.PAPER)));
    }

    @Test
    @DisplayName("A full page has no next page")
    public void fullPage() {
        addItems(PAGE_SIZE);
        Assertions.assertEquals(PAGE_SIZE, getVisibleItems().size());
        Assertions.assertFalse(ItemBlacklist.NEXT_PAGE.isSimilar(blacklist.getInventory().getItem(53)));
    }

    @Test
    @DisplayName("All items can be reached with the pages")
    public void pages() {
        for (int pages = 1; pages <= 2; pages++) {
            int count = PAGE_SIZE * pages + 1;
            service.getItems().clear();
            blacklist.setPage(0);
            addItems(count);

            Set<String> names = getVisibleItems();
            while (ItemBlacklist.NEXT_PAGE.isSimilar(blacklist.getInventory().getItem(53))) {
                blacklist.setPage(blacklist.getPage() + 1);
                blacklist.updateInventory();
                names.addAll(getVisibleItems());
            }
            Assertions.assertEquals(count, names.size());
            Assertions.assertEquals(pages, blacklist.getPage());
            Assertions.assertTrue(ItemBlacklist.PREV_PAGE.isSimilar(blacklist.getInventory().getItem(45)));
        }
    }
}
