package com.github.devcyntrix.deathchest.command;

import cloud.commandframework.Command;
import cloud.commandframework.meta.CommandMeta;
import com.github.devcyntrix.deathchest.DeathChestPlugin;
import com.github.devcyntrix.deathchest.api.report.Report;
import com.github.devcyntrix.deathchest.api.report.ReportStore;
import com.github.devcyntrix.deathchest.config.DeathChestConfig;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.DragType;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@DisplayName("Command tests")
public class CommandTest {

    private ServerMock server;
    private DeathChestPlugin plugin;
    private World world;
    private PlayerMock player;
    private PlayerMock admin;

    @BeforeEach
    public void setUp() throws IOException {
        this.server = MockBukkit.getOrCreateMock();
        this.world = server.addSimpleWorld("world");

        DeathChestConfig config;
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("default-config.yml")) {
            Assertions.assertNotNull(stream, "Missing config");
            config = DeathChestConfig.load(YamlConfiguration.loadConfiguration(new InputStreamReader(stream)));
        }

        DeathChestPlugin.setTest(true);
        this.plugin = MockBukkit.load(DeathChestPlugin.class, config);
        this.player = server.addPlayer("Steve");
        this.admin = server.addPlayer("Admin");
        this.admin.setOp(true);
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    private String execute(PlayerMock sender, String command) {
        while (sender.nextMessage() != null) ;
        server.dispatchCommand(sender, command);
        StringBuilder messages = new StringBuilder();
        for (String message = sender.nextMessage(); message != null; message = sender.nextMessage()) {
            messages.append(message).append('\n');
        }
        return messages.toString();
    }

    private DeathChestModel createChest(PlayerMock owner, int x, long expireAt) {
        DeathChestModel model = plugin.createDeathChest(new Location(world, x, 10, 7), expireAt, owner, new ItemStack(Material.DIAMOND, 5));
        plugin.getChestHistoryService().add(model);
        return model;
    }

    @Test
    @DisplayName("list shows only the own chests")
    public void list() {
        Assertions.assertTrue(execute(player, "deathchest list").contains("no death chests"));

        createChest(player, 111, System.currentTimeMillis() + 600_000);
        createChest(player, 222, -1);
        createChest(admin, 333, -1);

        String messages = execute(player, "deathchest list");
        Assertions.assertTrue(messages.matches("(?s).*111 10 7.*disappears in §c(10:00|09:59).*"), messages);
        Assertions.assertTrue(messages.matches("(?s).*222 10 7[^\\n]*never disappears.*"), messages);
        Assertions.assertFalse(messages.contains("333"), messages);
    }

    @Test
    @DisplayName("list has a teleport button for permitted players")
    public void listWithTeleport() {
        createChest(player, 50, -1);
        createChest(player, 100, -1);
        Assertions.assertFalse(execute(player, "deathchest list").contains("[Teleport]"));

        player.addAttachment(plugin, "deathchest.command.teleport", true);
        while (player.nextComponentMessage() != null) ;
        server.dispatchCommand(player, "deathchest list");
        Map<String, String> buttons = new HashMap<>();
        for (Component message = player.nextComponentMessage(); message != null; message = player.nextComponentMessage()) {
            String text = PlainTextComponentSerializer.plainText().serialize(message);
            message.children().stream()
                    .filter(child -> child.clickEvent() != null)
                    .forEach(child -> buttons.put(text.split(" ")[1], child.clickEvent().value()));
        }
        Assertions.assertEquals(Map.of("50", "/deathchest teleport Steve 1", "100", "/deathchest teleport Steve 2"), buttons);

        // Chests of older versions are not in the history
        plugin.createDeathChest(new Location(world, 150, 10, 7), 5, -1, player, new ItemStack(Material.DIAMOND));
        String messages = execute(player, "deathchest list");
        Assertions.assertTrue(messages.lines().filter(line -> line.contains("150 10 7")).noneMatch(line -> line.contains("[Teleport]")), messages);
        Assertions.assertEquals(2, messages.lines().filter(line -> line.contains("[Teleport]")).count(), messages);
    }

    @Test
    @DisplayName("help shows only permitted commands")
    public void help() {
        for (String command : List.of("deathchest", "deathchest help")) {
            String messages = execute(player, command);
            Assertions.assertTrue(messages.contains("/deathchest list"), messages);
            Assertions.assertFalse(messages.contains("restore"), messages);
            Assertions.assertFalse(messages.contains("reload"), messages);

            messages = execute(admin, command);
            Assertions.assertTrue(messages.contains("/deathchest restore <player> <id>"), messages);
            Assertions.assertTrue(messages.contains("/deathchest report create"), messages);
        }
    }

    @Test
    @DisplayName("Every command has a description")
    public void descriptions() throws Exception {
        CommandRegistry registry = CommandRegistry.create(plugin);
        registry.registerCommands(plugin);
        List<String> missing = registry.getCommandManager().commands().stream()
                .filter(command -> command.getCommandMeta().get(CommandMeta.DESCRIPTION).filter(text -> !text.isBlank()).isEmpty())
                .map((Command<CommandSender> command) -> registry.getCommandManager().commandSyntaxFormatter().apply(command.getArguments(), null))
                .sorted()
                .toList();
        // The parent commands only group the other ones
        Assertions.assertEquals(2, missing.size(), missing.toString());
        Assertions.assertTrue(missing.stream().allMatch(syntax -> syntax.startsWith("deathchest") && !syntax.contains("create")), missing.toString());
    }

    @Test
    @DisplayName("inspect needs a permission")
    public void inspectWithoutPermission() {
        createChest(player, 0, -1);
        execute(player, "deathchest inspect Steve 1");
        Assertions.assertNotEquals(9, player.getOpenInventory().getTopInventory() == null ? 0 : player.getOpenInventory().getTopInventory().getSize());
    }

    @Test
    @DisplayName("Items cannot be taken out of the inspection")
    public void inspect() {
        DeathChestModel model = createChest(player, 0, -1);
        execute(admin, "deathchest inspect Steve 1");

        Inventory inventory = admin.getOpenInventory().getTopInventory();
        Assertions.assertNotSame(model.getInventory(), inventory);
        Assertions.assertTrue(inventory.contains(Material.DIAMOND, 5));

        Assertions.assertTrue(admin.simulateInventoryClick(0).isCancelled());
        InventoryDragEvent drag = new InventoryDragEvent(admin.getOpenInventory(), null, new ItemStack(Material.DIRT), false, Map.of(1, new ItemStack(Material.DIRT)));
        Assertions.assertEquals(DragType.EVEN, drag.getType());
        plugin.getChestInspectionService().onDrag(drag);
        Assertions.assertTrue(drag.isCancelled());

        Assertions.assertTrue(inventory.contains(Material.DIAMOND, 5));
        Assertions.assertFalse(admin.getInventory().contains(Material.DIAMOND));
        Assertions.assertTrue(model.getInventory().contains(Material.DIAMOND, 5));
    }

    @Test
    @DisplayName("Inspection is closed if the plugin is disabled")
    public void inspectionIsClosedOnDisable() {
        createChest(player, 0, -1);
        execute(admin, "deathchest inspect Steve 1");
        Inventory inventory = admin.getOpenInventory().getTopInventory();
        Assertions.assertTrue(inventory.contains(Material.DIAMOND));

        server.getPluginManager().disablePlugin(plugin);
        Assertions.assertNotSame(inventory, admin.getOpenInventory().getTopInventory());
    }

    /**
     * MockBukkit doesn't support {@link org.bukkit.plugin.java.JavaPlugin#getPlugin} which is used by the create command
     */
    private void addReport() {
        plugin.getReportService().addReport(new Report(new Date(), Set.of(), plugin.getDeathChestConfig(), Map.of()));
    }

    @Test
    @DisplayName("Reports can be listed and deleted")
    public void reports() {
        Assertions.assertTrue(execute(admin, "deathchest report latest").contains("No report found"));

        addReport();
        Assertions.assertFalse(execute(admin, "deathchest report latest").contains("No report found"));
        Assertions.assertEquals(1, plugin.getReportService().getReports().size());
        // The sound is an interface on newer servers
        Assertions.assertNotNull(plugin.getDeathChestConfig().chestOptions().thiefProtectionOptions().sound());
        Assertions.assertEquals(plugin.getDeathChestConfig().chestOptions().thiefProtectionOptions().sound(),
                plugin.getReportService().getLatestReport().config().chestOptions().thiefProtectionOptions().sound());
        Date date = plugin.getReportService().getReportDates().first();
        Assertions.assertTrue(execute(admin, "deathchest report list").contains(date.toString()));

        String iso = ReportStore.formatISO(date);
        Assertions.assertTrue(execute(admin, "deathchest report delete " + iso).contains("successfully"));
        Assertions.assertTrue(execute(admin, "deathchest report delete " + iso).contains("Cannot find report"));

        addReport();
        execute(admin, "deathchest report deleteall");
        Assertions.assertTrue(plugin.getReportService().getReports().isEmpty());
    }

    @Test
    @DisplayName("Admin commands need a permission")
    public void adminCommandsWithoutPermission() {
        DeathChestModel model = createChest(player, 0, -1);
        execute(player, "deathchest report create");
        execute(player, "deathchest deleteinworld world");
        execute(player, "deathchest blacklist");

        Assertions.assertTrue(plugin.getReportService().getReports().isEmpty());
        Assertions.assertEquals(List.of(model), plugin.getChests().toList());
        Assertions.assertNotSame(plugin.getBlacklist().getInventory(), player.getOpenInventory().getTopInventory());

        execute(admin, "deathchest blacklist");
        Assertions.assertSame(plugin.getBlacklist().getInventory(), admin.getOpenInventory().getTopInventory());
    }

    @Test
    @DisplayName("teleport moves the admin next to the chest")
    public void teleport() {
        world.getBlockAt(100, 9, 7).getRelative(BlockFace.EAST).setType(Material.STONE);
        createChest(player, 100, -1);
        Location start = player.getLocation();
        execute(player, "deathchest teleport Steve 1");
        Assertions.assertEquals(start, player.getLocation(), "Command is available without permission");

        for (String command : List.of("teleport", "tp")) {
            admin.teleport(start);
            Assertions.assertTrue(execute(admin, "deathchest " + command + " Steve 1").contains("teleported"));
            Location location = admin.getLocation();
            Assertions.assertEquals(world, location.getWorld());
            Assertions.assertTrue(location.distance(new Location(world, 100.5, 10, 7.5)) <= 1.01, location.toString());
            Assertions.assertTrue(location.getBlock().isEmpty());
        }
        Assertions.assertTrue(execute(admin, "deathchest tp Steve 5").contains("not found"));
    }

    @Test
    @DisplayName("teleport tells if the chest doesn't exist anymore")
    public void teleportToDestroyedChest() {
        plugin.getDeathChestService().destroyChest(createChest(player, 100, -1));
        world.getBlockAt(100, 9, 7).setType(Material.STONE);
        Assertions.assertTrue(execute(admin, "deathchest tp Steve 1").contains("doesn't exist anymore"));
    }

    @Test
    @DisplayName("teleport is refused if there is no safe position")
    public void unsafeTeleport() {
        for (int x = -3; x <= 3; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    world.getBlockAt(100 + x, 10 + y, 7 + z).setType(Material.LAVA);
                }
            }
        }
        createChest(player, 100, -1);
        Location start = admin.getLocation();

        admin.setGameMode(GameMode.SURVIVAL);
        Assertions.assertTrue(execute(admin, "deathchest tp Steve 1").contains("no safe position"));
        Assertions.assertEquals(start, admin.getLocation());

        admin.setGameMode(GameMode.SPECTATOR);
        execute(admin, "deathchest tp Steve 1");
        Assertions.assertEquals(new Location(world, 100.5, 11, 7.5), admin.getLocation());
    }
}
