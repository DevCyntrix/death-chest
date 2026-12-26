package com.github.devcyntrix.deathchest;

import com.github.devcyntrix.api.event.InventoryChangeSlotItemListener;
import com.github.devcyntrix.deathchest.api.compatibility.CompatibilityLoader;
import com.github.devcyntrix.deathchest.api.compatibility.CompatibilityManager;
import com.github.devcyntrix.deathchest.api.DeathChestStore;
import com.github.devcyntrix.deathchest.command.CommandRegistry;
import com.github.devcyntrix.deathchest.config.*;
import com.github.devcyntrix.deathchest.feature.animation.AnimationService;
import com.github.devcyntrix.deathchest.feature.animation.BreakAnimationChestListener;
import com.github.devcyntrix.deathchest.feature.audit.AuditService;
import com.github.devcyntrix.deathchest.feature.audit.GsonAuditStore;
import com.github.devcyntrix.deathchest.feature.blacklist.ItemBlacklist;
import com.github.devcyntrix.deathchest.feature.blacklist.ItemBlacklistListener;
import com.github.devcyntrix.deathchest.feature.blacklist.ItemBlacklistService;
import com.github.devcyntrix.deathchest.feature.blacklist.ItemBlacklistStore;
import com.github.devcyntrix.deathchest.feature.chest.*;
import com.github.devcyntrix.deathchest.feature.chest.store.MemoryStore;
import com.github.devcyntrix.deathchest.feature.chest.store.YamlStore;
import com.github.devcyntrix.deathchest.feature.chest.views.BlockCreationChestListener;
import com.github.devcyntrix.deathchest.feature.chest.views.CloseInventoryChestListener;
import com.github.devcyntrix.deathchest.feature.expiration.ExpirationChestListener;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryListener;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryService;
import com.github.devcyntrix.deathchest.feature.history.ChestHistoryStore;
import com.github.devcyntrix.deathchest.feature.history.ChestInspectionService;
import com.github.devcyntrix.deathchest.feature.hologram.HologramService;
import com.github.devcyntrix.deathchest.feature.hologram.HologramChestListener;
import com.github.devcyntrix.deathchest.feature.lastchest.LastDeathChestListener;
import com.github.devcyntrix.deathchest.feature.lastchest.LastDeathChestService;
import com.github.devcyntrix.deathchest.feature.lastsafelocation.LastSafeLocationListener;
import com.github.devcyntrix.deathchest.feature.lastsafelocation.LastSafeLocationService;
import com.github.devcyntrix.deathchest.feature.lock.LWCCompatibility;
import com.github.devcyntrix.deathchest.feature.lock.LocketteXCompatibility;
import com.github.devcyntrix.deathchest.feature.notification.GlobalNotificationListener;
import com.github.devcyntrix.deathchest.feature.notification.PlayerNotificationListener;
import com.github.devcyntrix.deathchest.feature.particle.ParticleChestListener;
import com.github.devcyntrix.deathchest.feature.placeholder.PlaceholderAPICompatibility;
import com.github.devcyntrix.deathchest.feature.placeholder.PlaceholderService;
import com.github.devcyntrix.deathchest.feature.protection.ProtectionService;
import com.github.devcyntrix.deathchest.feature.report.GsonReportStore;
import com.github.devcyntrix.deathchest.feature.report.ReportService;
import com.github.devcyntrix.deathchest.feature.update.UpdateService;
import com.github.devcyntrix.deathchest.feature.update.views.AdminJoinNotificationView;
import com.github.devcyntrix.deathchest.feature.update.views.AdminNotificationView;
import com.github.devcyntrix.deathchest.feature.update.views.ConsoleNotificationView;
import com.github.devcyntrix.deathchest.util.adapter.DurationAdapter;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.inject.Singleton;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.logging.Level;
import java.util.stream.Stream;

import static com.github.devcyntrix.deathchest.api.report.ReportStore.DATE_FORMAT_CONFIG;

/**
 * This plugin creates chests if a player dies and will destroy them after a specific time.
 * You can download this plugin on SpigotMC: <a href="https://www.spigotmc.org/resources/death-chest.101066/">https://www.spigotmc.org/resources/death-chest.101066/</a>
 * You are welcome to contribute to this plugin!
 */
@Singleton
public class DeathChestPlugin extends JavaPlugin implements com.github.devcyntrix.deathchest.api.DeathChestService {

    private static boolean placeholderAPIEnabled;
    private static boolean test;

    private DeathChestConfig deathChestConfig;

    private AnimationService animationService;
    private ProtectionService protectionService;

    private ReportService reportService;

    private AuditService auditService;

    private ItemBlacklistStore blacklistStore;
    private ItemBlacklistService blacklistService;
    private ItemBlacklist blacklist;

    private LastDeathChestService lastDeathChestService;

    @Nullable
    private UpdateService updateService;

    private PlaceholderService placeHolderService;

    private HologramService hologramService;

    private DeathChestStore deathChestStore;
    private DeathChestService deathChestService;

    private LastSafeLocationService lastSafeLocationService;

    @Nullable
    private ChestHistoryService chestHistoryService;
    private ChestInspectionService chestInspectionService;

    private BukkitAudiences audiences;

    private CompatibilityManager compatibilityManager;

    // Necessary for plugin initialization for the bukkit plugin manager
    public DeathChestPlugin() {
    }

    public DeathChestPlugin(DeathChestConfig config) {
        this.deathChestConfig = config;
    }


    /**
     * This method cleans the whole plugin up
     */
    @Override
    public void onDisable() {

        // Saves the blacklist
        if (this.blacklistService != null) {
            try {
                this.blacklistService.close();
            } catch (IOException e) {
                getLogger().log(Level.SEVERE, "Failed to save the item black list", e);
            }
            this.blacklistService = null;
        }

        // Unregisters the thief protection and the bypass permission
        PluginManager pluginManager = Bukkit.getPluginManager();
        try {
            ThiefProtectionOptions protectionOptions = getDeathChestConfig().chestOptions().thiefProtectionOptions();
            if (protectionOptions.enabled()) {
                debug(0, "Disabling chest protection...");
                debug(1, "Removing permissions...");
                if (pluginManager.getPermission(protectionOptions.permission()) != null) {
                    pluginManager.removePermission(protectionOptions.permission());
                    debug(2, "Permission \"%s\" removed.".formatted(protectionOptions.permission()));
                } else {
                    getLogger().warning("Expected configured permission but the permission \"%s\" wasn't registered.".formatted(protectionOptions.permission()));
                }
                if (pluginManager.getPermission(protectionOptions.bypassPermission()) != null) {
                    pluginManager.removePermission(protectionOptions.bypassPermission());
                    debug(2, "Permission \"%s\" removed.".formatted(protectionOptions.bypassPermission()));
                } else {
                    getLogger().warning("Expected configured permission but the permission \"%s\" wasn't registered.".formatted(protectionOptions.bypassPermission()));
                }
            }
        } catch (Exception e) {
            getLogger().log(Level.WARNING, "Failed to remove the permission of the chest-protection", e);
        }

        // Disables the update controller/routine
        if (this.updateService != null) {
            this.updateService.close();
            this.updateService = null;
        }

        // Unregisters the death chest service
        ServicesManager servicesManager = getServer().getServicesManager();
        debug(0, "Removing death chest service...");
        servicesManager.unregisterAll(this);

        // Disables the hologram controller
        if (this.hologramService != null) {
            this.hologramService.close();
            this.hologramService = null;
        }

        // Unloads all death chests
        if (this.deathChestService != null) {
            try {
                this.deathChestService.close();
            } catch (Exception e) {
                getLogger().log(Level.SEVERE, "Failed to close the death chest controller", e);
            }
            this.deathChestService = null;
        }

        // Saves the death chest in the storage
        if (this.deathChestStore != null) {
            try {
                this.deathChestStore.close();
            } catch (IOException e) {
                getLogger().log(Level.SEVERE, "Failed to close the death chest storage", e);
            }
            this.deathChestStore = null;
        }

        if (this.chestInspectionService != null) {
            this.chestInspectionService.close();
            this.chestInspectionService = null;
        }

        // Saves the remaining changes of the chest history
        if (this.chestHistoryService != null) {
            this.chestHistoryService.close();
            this.chestHistoryService = null;
        }

        // Disable the audit system
        if (this.auditService != null) {
            try {
                auditService.close();
            } catch (Exception e) {
                getLogger().log(Level.WARNING, "Failed to close the audit manager", e);
            }
            this.auditService = null;
        }

        // Disable all compatibilities
        if (this.compatibilityManager != null) {
            this.compatibilityManager.disableCompatibilities();
        }

        if (this.audiences != null) {
            this.audiences.close();
            this.audiences = null;
        }

        // Unregister all listeners
        HandlerList.unregisterAll(this);
    }

    @Override
    public void onLoad() {
        PluginManager pluginManager = Bukkit.getPluginManager();
        Plugin plugin = pluginManager.getPlugin("WorldGuard");
        if (plugin != null) {
            debug(0, "Registering death chest flag to WorldGuard...");
            WorldGuardDeathChestFlag.register();
        }

        ServicesManager servicesManager = getServer().getServicesManager();
        debug(0, "Registering death chest service...");
        servicesManager.register(com.github.devcyntrix.deathchest.api.DeathChestService.class, this, this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        debug(0, "Loading configuration file...");
        if (!isTest())
            reloadConfig();

        initializeServices();

        debug(0, "Registering commands...");
        try {
            CommandRegistry.create(this).registerCommands(this);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        if (!test) {
            debug(0, "Starting metrics...");
            new Metrics(this, BSTATS_ID);
        }
    }

    private void initializeServices() {
        placeholderAPIEnabled = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");

        debug(0, "Creating hologram controller...");
        this.hologramService = new HologramService(this);

        debug(0, "Selecting animation service...");
        this.animationService = new AnimationService(this, this.deathChestConfig.preferredBlockBreakAnimationService());
        debug(0, "Selecting protection services...");
        this.protectionService = new ProtectionService(this);

        PluginManager pluginManager = getServer().getPluginManager();

        // Registers the protection permissions if they are not registered
        try {
            ThiefProtectionOptions protectionOptions = getDeathChestConfig().chestOptions().thiefProtectionOptions();
            if (protectionOptions.enabled()) {
                debug(0, "Configuring chest protection...");
                debug(1, "Registering permissions...");
                if (pluginManager.getPermission(protectionOptions.permission()) == null) {
                    pluginManager.addPermission(new org.bukkit.permissions.Permission(protectionOptions.permission()));
                    debug(2, "Permission \"%s\" registered.".formatted(protectionOptions.permission()));
                }
                if (pluginManager.getPermission(protectionOptions.bypassPermission()) == null) {
                    pluginManager.addPermission(new org.bukkit.permissions.Permission(protectionOptions.bypassPermission()));
                    debug(2, "Permission \"%s\" registered.".formatted(protectionOptions.bypassPermission()));
                }
            }
        } catch (Exception e) {
            getLogger().log(Level.WARNING, "Failed to register the permission of the chest-protection", e);
        }

        this.blacklistStore = new ItemBlacklistStore(new File(getDataFolder(), "blacklist.yml"));
        this.blacklistService = new ItemBlacklistService(this.blacklistStore);
        this.blacklist = new ItemBlacklist(this.blacklistService);

        this.reportService = new ReportService(new GsonReportStore(new File(getDataFolder(), "reports")));
        debug(0, "Using gson report manager");

        this.auditService = new AuditService(new GsonAuditStore(new File(getDataFolder(), "audits")));
        debug(0, "Using gson audit manager");

        debug(0, "Setting up the last safe location controller...");
        this.lastSafeLocationService = new LastSafeLocationService(this);
        this.lastDeathChestService = new LastDeathChestService();

        this.chestInspectionService = new ChestInspectionService();
        pluginManager.registerEvents(this.chestInspectionService, this);

        ChestHistoryOptions chestHistoryOptions = getDeathChestConfig().chestHistoryOptions();
        if (chestHistoryOptions.enabled()) {
            debug(0, "Using chest history");
            ChestHistoryStore store = new ChestHistoryStore(new File(getDataFolder(), "history"), chestHistoryOptions.maxChestsPerPlayer(), getLogger());
            this.chestHistoryService = new ChestHistoryService(this, store);
            pluginManager.registerEvents(new ChestHistoryListener(this, this.chestHistoryService, isTest() ? player -> {
            } : Player::saveData), this);
        }

        try {
            debug(0, "Using death chest yaml storage");
            if (!test) {
                this.deathChestStore = new YamlStore();
            } else {
                this.deathChestStore = new MemoryStore();
            }

            this.deathChestService = new DeathChestService(this, getLogger(), this.auditService, this.deathChestStore);
            this.placeHolderService = new PlaceholderService(getDeathChestConfig(), this.deathChestService);

            debug(0, "Initializing death chest storage...");
            this.deathChestStore.init(this, deathChestStore.getDefaultOptions());

            // Register adapters...

            BlockCreationChestListener adapter = new BlockCreationChestListener(this);
            this.deathChestService.registerAdapter(adapter);
            getServer().getPluginManager().registerEvents(adapter, this);

            this.deathChestService.registerAdapter(new CloseInventoryChestListener(this));
            this.deathChestService.registerAdapter(new ExpirationChestListener(this));

            HologramOptions hologramOptions = getDeathChestConfig().hologramOptions();
            if (hologramOptions.enabled()) {
                this.deathChestService.registerAdapter(new HologramChestListener(this, hologramService, hologramOptions, placeHolderService));
            }

            BreakAnimationOptions breakAnimationOptions = getDeathChestConfig().breakAnimationOptions();
            if (breakAnimationOptions.enabled()) {
                this.deathChestService.registerAdapter(new BreakAnimationChestListener(this, getAnimationService(), breakAnimationOptions));
            }

            ParticleOptions particleOptions = getDeathChestConfig().particleOptions();
            if (particleOptions.enabled()) {
                this.deathChestService.registerAdapter(new ParticleChestListener(this, particleOptions));
            }

            debug(0, "Loading chests...");
            this.deathChestService.loadChests(); // Loads the chests to the cache
        } catch (IOException e) {
            getLogger().severe("Failed to initialize the storage. Please check your configuration file.");
            throw new RuntimeException(e);
        }

        CompatibilityLoader loader = new CompatibilityLoader();
        this.compatibilityManager = new CompatibilityManager(this, loader);
        this.compatibilityManager.registerCompatibility(LWCCompatibility.class);
        this.compatibilityManager.registerCompatibility(LocketteXCompatibility.class);
        this.compatibilityManager.registerCompatibility(PlaceholderAPICompatibility.class);
        this.compatibilityManager.enableCompatibilities();

        debug(0, "Registering event listeners...");
        pluginManager.registerEvents(new SpawnChestListener(this), this);
        pluginManager.registerEvents(new ChestInteractionListener(this), this);
        pluginManager.registerEvents(new ChestDestroyListener(this), this);
        pluginManager.registerEvents(new LastDeathChestListener(this), this);
        pluginManager.registerEvents(new WorldUnloadListener(this), this);
        pluginManager.registerEvents(new ItemBlacklistListener(this.blacklistService, blacklist), this);
        pluginManager.registerEvents(new InventoryChangeSlotItemListener(), this);
        pluginManager.registerEvents(new InventoryChangeSlotItemListener(blacklist), this);
        pluginManager.registerEvents(new PlayerNotificationListener(this), this);
        pluginManager.registerEvents(new GlobalNotificationListener(this), this);
        pluginManager.registerEvents(new LastSafeLocationListener(this), this);

        // Checks for updates
        if (this.deathChestConfig.updateChecker()) {
            debug(0, "Starting update checker...");
            this.updateService = new UpdateService(this);
            this.updateService.subscribe(new ConsoleNotificationView(this, getLogger()));
            this.updateService.subscribe(new AdminNotificationView(this));
            getServer().getPluginManager().registerEvents(new AdminJoinNotificationView(this, updateService), this);
        }
    }

    /**
     * Checks for the current config version to avoid conflicts if the user updates the plugin. The config will
     * recreate and the old config file will rename to config.yml.old.
     */
    private void checkConfigVersion() {

        // Recreate the config when the config version is too old.
        if (getConfig().getInt("config-version", 0) != DeathChestConfig.CONFIG_VERSION) {
            debug(1, "Found old configuration file.");
            File configFile = new File(getDataFolder(), "config.yml");
            if (configFile.isFile()) {
                File oldConfigFile = new File(getDataFolder(), "config.yml.old");
                boolean b = configFile.renameTo(oldConfigFile);
                debug(1, "Found old configuration file.");
                debug(1, "Renamed the config.yml -> config.yml.old");
                if (!b) {
                    throw new IllegalStateException("Failed to rename the configuration file to old.");
                }
            }
        }
    }

    @Override
    public boolean isDebugMode() {
        return deathChestConfig != null && deathChestConfig.debug() || Boolean.getBoolean("deathchest.debug");
    }

    @Override
    public @Nullable DeathChestModel getLastChest(@NotNull Player player) {
        return this.lastDeathChestService.getLastDeathChest(player);
    }

    /**
     * Creates snapshots of all current valid chests and hand over the snapshots to the storage system which saves them.
     */
    @Override
    public void saveChests() {
        this.deathChestService.saveChests();
    }

    /**
     * Reloads the configuration file of the plugin
     */
    public void reload() {
        onDisable();
        reloadConfig();
        initializeServices();
    }

    @Override
    public void reloadConfig() {
        super.reloadConfig();
        debug(0, "Checking config version...");
        checkConfigVersion();
        saveDefaultConfig();
        debug(1, "Parsing configuration file...");
        this.deathChestConfig = DeathChestConfig.load(getConfig());
        if (isDebugMode()) {
            Gson gson = new GsonBuilder()
                    .setPrettyPrinting()
                    .setDateFormat(DATE_FORMAT_CONFIG, DATE_FORMAT_CONFIG)
                    .registerTypeAdapter(Duration.class, new DurationAdapter())
                    .create();
            debug(1, "Configuration: " + gson.toJson(this.deathChestConfig));
        }
    }

    /**
     * Checks if a chest can place on a certain position in the world.
     *
     * @param location the location where the chest should be placed.
     * @return true if the chest can be placed at the position
     */
    @Override
    public boolean canPlaceChestAt(@NotNull Location location) {
        World world = location.getWorld();
        if (world == null)
            return false;
        if (location.getY() < world.getMinHeight())
            return false;
        if (location.getY() >= world.getMaxHeight())
            return false;

        return deathChestService.getChest(location) == null && !location.getBlock().getType().isSolid() && location.getBlock().getType() != Material.NETHER_PORTAL;
    }

    @Override
    public @NotNull DeathChestModel createDeathChest(@NotNull Location location, ItemStack @NotNull ... items) {
        return createDeathChest(location, null, items);
    }

    @Override
    public @NotNull DeathChestModel createDeathChest(@NotNull Location location, @Nullable Player player, ItemStack @NotNull ... items) {
        return createDeathChest(location, -1, player, items);
    }

    @Override
    public @NotNull DeathChestModel createDeathChest(@NotNull Location location, long expireAt, @Nullable Player player, ItemStack @NotNull ... items) {
        return createDeathChest(location, System.currentTimeMillis(), expireAt, player, items);
    }

    @Override
    public @NotNull DeathChestModel createDeathChest(@NotNull Location location, long createdAt, long expireAt, @Nullable Player player, boolean isProtected, ItemStack @NotNull ... items) {
        return this.deathChestService.createChest(location, createdAt, expireAt, player, isProtected, items);
    }

    @Override
    public @NotNull Stream<@NotNull DeathChestModel> getChests() {
        return this.deathChestService.getChests().stream();
    }

    @Override
    public @NotNull Stream<@NotNull DeathChestModel> getChests(@NotNull World world) {
        return this.deathChestService.getChests(world).stream();
    }

    public String getPrefix() {
        return "§cᴅᴇᴀᴛʜ ᴄʜᴇꜱᴛ §8︳ §r";
    }

    @NotNull
    @Override
    public File getFile() {
        return super.getFile();
    }

    public static boolean isPlaceholderAPIEnabled() {
        return placeholderAPIEnabled;
    }

    public DeathChestConfig getDeathChestConfig() {
        return deathChestConfig;
    }

    @Override
    public @org.jspecify.annotations.Nullable AnimationService getAnimationService() {
        return animationService;
    }

    @Override
    public @NonNull ProtectionService getProtectionService() {
        return protectionService;
    }

    public ReportService getReportService() {
        return reportService;
    }

    public AuditService getAuditService() {
        return auditService;
    }

    public ItemBlacklistStore getBlacklistStore() {
        return blacklistStore;
    }

    public ItemBlacklistService getBlacklistService() {
        return blacklistService;
    }

    public ItemBlacklist getBlacklist() {
        return blacklist;
    }

    public LastDeathChestService getLastDeathChestService() {
        return lastDeathChestService;
    }

    public @Nullable UpdateService getUpdateService() {
        return updateService;
    }

    public PlaceholderService getPlaceHolderService() {
        return placeHolderService;
    }

    @Override
    public @org.jspecify.annotations.Nullable HologramService getHologramService() {
        return hologramService;
    }

    public DeathChestStore getDeathChestStore() {
        return deathChestStore;
    }

    public DeathChestService getDeathChestService() {
        return deathChestService;
    }

    /**
     * @return the history of the chests or null if it is disabled
     */
    public @Nullable ChestHistoryService getChestHistoryService() {
        return chestHistoryService;
    }

    public ChestInspectionService getChestInspectionService() {
        return chestInspectionService;
    }

    public LastSafeLocationService getLastSafeLocationService() {
        return lastSafeLocationService;
    }

    /**
     * Returns the receiver for messages with components. Paper supports them without a library. The library doesn't work
     * with the Adventure version of Paper 26.2 and newer, so it is only used if it is necessary (e.g. Spigot).
     *
     * @param sender the player or the console
     * @return the audience of the sender
     */
    public @NotNull Audience getAudience(@NotNull CommandSender sender) {
        if ((Object) sender instanceof Audience audience)
            return audience;
        return getAudiences().sender(sender);
    }

    /**
     * Use {@link #getAudience(CommandSender)} to support newer Paper versions.
     */
    public BukkitAudiences getAudiences() {
        if (audiences == null)
            audiences = BukkitAudiences.create(this);
        return audiences;
    }

    public CompatibilityManager getCompatibilityManager() {
        return compatibilityManager;
    }

    public static boolean isTest() {
        return test;
    }

    public static void setTest(boolean test) {
        DeathChestPlugin.test = test;
    }

    // DO NOT TOUCH THIS
    public static final int RESOURCE_ID = 101066;
    public static final int BSTATS_ID = 14866;

}
