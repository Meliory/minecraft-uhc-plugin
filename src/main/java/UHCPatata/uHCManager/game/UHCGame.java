package UHCPatata.uHCManager.game;

import UHCPatata.uHCManager.config.UHCConfig;
import UHCPatata.uHCManager.managers.*;
import UHCPatata.uHCManager.timer.UHCTimer;
import UHCPatata.uHCManager.timer.TimerState;
import UHCPatata.uHCManager.utils.TimeFormatter;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class UHCGame {
    private final Plugin plugin;
    private final UHCConfig config;
    private final UHCTimer timer;
    private final GameRuleManager gameRuleManager;
    private final WorldBorderManager borderManager;
    private final AnnouncementManager announcementManager;
    private final ActionBarManager actionBarManager;
    private final LootTableManager lootTableManager;
    private final PlayerSpreadManager playerSpreadManager;
    private final SoundManager soundManager;

    private GamePhase currentPhase;
    private BukkitRunnable gameLoop;

    private int countdownSeconds;
    private long pvpEnableTime;
    private long borderStartTime;
    private long borderDuration;
    private long deathmatchTime;
    private long announcementInterval;
    private List<Integer> customAnnouncementTimes;
    private Set<Integer> triggeredAnnouncements;

    private boolean pvpEnabled;
    private boolean borderClosing;
    private boolean inDeathmatch;

    public UHCGame(Plugin plugin, UHCConfig config) {
        this.plugin = plugin;
        this.config = config;

        long durationSeconds = config.getLong("event_duration_seconds", 10800);
        this.timer = new UHCTimer(plugin, durationSeconds * 1000);

        this.gameRuleManager = new GameRuleManager(plugin);
        this.borderManager = new WorldBorderManager(
            plugin,
            config.getBoolean("world_border.nether_sync", true),
            config.getBoolean("world_border.end_sync", false)
        );
        this.announcementManager = new AnnouncementManager(plugin);
        this.actionBarManager = new ActionBarManager(plugin);
        this.lootTableManager = new LootTableManager(plugin);
        this.playerSpreadManager = new PlayerSpreadManager(plugin);
        this.soundManager = new SoundManager(plugin, config);

        this.currentPhase = GamePhase.WAITING;
        this.triggeredAnnouncements = new HashSet<>();

        loadConfiguration();
        setupLootTables();
    }

    private void loadConfiguration() {
        countdownSeconds = config.getInt("timings.countdown_seconds", 10);
        pvpEnableTime = config.getLong("timings.pvp_enable_at_seconds", 10) * 1000;
        borderStartTime = config.getLong("timings.border_start_closing_at_seconds", 5400) * 1000;
        borderDuration = config.getLong("timings.border_close_duration_seconds", 1800) * 1000;
        deathmatchTime = config.getLong("timings.deathmatch_start_at_seconds", 9000) * 1000;
        announcementInterval = config.getLong("timings.announcement_interval_seconds", 1800) * 1000;
        customAnnouncementTimes = config.getCustomAnnouncementTimes();

        plugin.getLogger().info("[UHC Game] Configuration loaded");
    }

    @SuppressWarnings("unchecked")
    private void setupLootTables() {
        Object lootTablesObj = config.get("loot_tables");
        if (!(lootTablesObj instanceof Map)) {
            return;
        }

        Map<String, Map<String, Object>> lootTables = (Map<String, Map<String, Object>>) lootTablesObj;

        for (Map.Entry<String, Map<String, Object>> entry : lootTables.entrySet()) {
            String entityName = entry.getKey().replace("minecraft:entities/", "").toUpperCase();

            try {
                EntityType entityType = EntityType.valueOf(entityName);
                Map<String, Object> modifications = entry.getValue();

                List<Material> removeItems = new ArrayList<>();
                if (modifications.containsKey("remove_items")) {
                    List<?> removeList = (List<?>) modifications.get("remove_items");
                    for (Object item : removeList) {
                        String materialName = item.toString().replace("minecraft:", "").toUpperCase();
                        try {
                            removeItems.add(Material.valueOf(materialName));
                        } catch (IllegalArgumentException e) {
                            plugin.getLogger().warning("[UHC Game] Unknown material: " + materialName);
                        }
                    }
                }

                Map<Material, Integer> addItems = new HashMap<>();
                if (modifications.containsKey("add_items")) {
                    Map<?, ?> addMap = (Map<?, ?>) modifications.get("add_items");
                    for (Map.Entry<?, ?> addEntry : addMap.entrySet()) {
                        String materialName = addEntry.getKey().toString().replace("minecraft:", "").toUpperCase();
                        int amount = ((Number) addEntry.getValue()).intValue();
                        try {
                            addItems.put(Material.valueOf(materialName), amount);
                        } catch (IllegalArgumentException e) {
                            plugin.getLogger().warning("[UHC Game] Unknown material: " + materialName);
                        }
                    }
                }

                lootTableManager.addModification(entityType, removeItems, addItems);

            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("[UHC Game] Unknown entity type: " + entityName);
            }
        }
    }

    public void start() {
        if (currentPhase != GamePhase.WAITING) {
            plugin.getLogger().warning("[UHC Game] Cannot start game from phase: " + currentPhase);
            return;
        }

        plugin.getLogger().info("[UHC Game] Starting UHC game");
        currentPhase = GamePhase.COUNTDOWN;

        gameRuleManager.applyGameRules(config.getGameRules());

        int initialSize = config.getInt("world_border.initial_size", 2000);
        borderManager.setInitialSize(initialSize);

        spreadPlayersAtStart();

        startCountdown();
    }

    private void startCountdown() {
        for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
            player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                org.bukkit.potion.PotionEffectType.SLOWNESS,
                (countdownSeconds + 2) * 20,
                255,
                false,
                false,
                false
            ));
            player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                org.bukkit.potion.PotionEffectType.JUMP_BOOST,
                (countdownSeconds + 2) * 20,
                128,
                false,
                false,
                false
            ));
            player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                org.bukkit.potion.PotionEffectType.DARKNESS,
                (countdownSeconds + 2) * 20,
                1,
                false,
                false,
                false
            ));
        }

        new BukkitRunnable() {
            int remaining = countdownSeconds;

            @Override
            public void run() {
                if (remaining <= 0) {
                    cancel();
                    removeCountdownEffects();
                    startMainGame();
                    return;
                }

                announcementManager.announceCountdown(remaining);

                if (remaining <= 3) {
                    soundManager.playSound("countdown_final");
                } else {
                    soundManager.playSound("countdown");
                }

                remaining--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void removeCountdownEffects() {
        for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
            player.removePotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS);
            player.removePotionEffect(org.bukkit.potion.PotionEffectType.JUMP_BOOST);
            player.removePotionEffect(org.bukkit.potion.PotionEffectType.DARKNESS);
        }
        plugin.getLogger().info("[UHC Game] Countdown effects removed");
    }

    private void startMainGame() {
        currentPhase = GamePhase.GRACE_PERIOD;
        pvpEnabled = false;
        borderClosing = false;
        inDeathmatch = false;
        triggeredAnnouncements.clear();

        timer.start();
        announcementManager.announceStart();
        soundManager.playSound("start");

        actionBarManager.start(() -> actionBarManager.updateActionBar(timer.getRemainingMillis()));

        startGameLoop();

        plugin.getLogger().info("[UHC Game] Main game started");
    }

    private void spreadPlayersAtStart() {
        boolean spreadEnabled = config.getBoolean("player_spread.enabled", true);

        if (!spreadEnabled) {
            plugin.getLogger().info("[UHC Game] Player spread is disabled");
            return;
        }

        boolean useOverworldOnly = config.getBoolean("player_spread.use_overworld_only", true);
        org.bukkit.World targetWorld = null;

        if (useOverworldOnly) {
            for (org.bukkit.World world : plugin.getServer().getWorlds()) {
                if (world.getEnvironment() == org.bukkit.World.Environment.NORMAL) {
                    targetWorld = world;
                    break;
                }
            }
        } else {
            targetWorld = plugin.getServer().getWorlds().get(0);
        }

        if (targetWorld == null) {
            plugin.getLogger().warning("[UHC Game] No valid world found for player spread");
            return;
        }

        long timeOfDay = config.getLong("teleport_settings.time_of_day", 0);
        targetWorld.setTime(timeOfDay);
        plugin.getLogger().info("[UHC Game] Set world time to: " + timeOfDay);

        List<org.bukkit.entity.Player> onlinePlayers = new ArrayList<>(plugin.getServer().getOnlinePlayers());

        if (onlinePlayers.isEmpty()) {
            plugin.getLogger().warning("[UHC Game] No players online to spread");
            return;
        }

        boolean clearInventory = config.getBoolean("teleport_settings.clear_inventory", false);
        String gamemodeStr = config.getString("teleport_settings.gamemode", "SURVIVAL");

        for (org.bukkit.entity.Player player : onlinePlayers) {
            if (clearInventory) {
                player.getInventory().clear();
                player.getEnderChest().clear();
                plugin.getLogger().info("[UHC Game] Cleared inventory for " + player.getName());
            }

            try {
                org.bukkit.GameMode gamemode = org.bukkit.GameMode.valueOf(gamemodeStr.toUpperCase());
                player.setGameMode(gamemode);
                plugin.getLogger().info("[UHC Game] Set gamemode for " + player.getName() + " to " + gamemode);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("[UHC Game] Invalid gamemode: " + gamemodeStr);
            }
        }

        applyStarterKit(onlinePlayers);

        int initialBorderSize = config.getInt("world_border.initial_size", 2000);
        double spreadPercentage = config.getDouble("player_spread.spread_radius_percentage", 0.95);
        double spreadRadius = initialBorderSize * spreadPercentage;

        double startAngle = config.getDouble("player_spread.start_angle_degrees", 0.0);

        plugin.getLogger().info("[UHC Game] Spreading " + onlinePlayers.size() +
                              " players in " + targetWorld.getName() +
                              " with radius " + String.format("%.2f", spreadRadius) +
                              " (near border)");

        playerSpreadManager.spreadPlayersWithOffset(onlinePlayers, targetWorld, spreadRadius, startAngle);
        soundManager.playSound("teleport");
    }

    @SuppressWarnings("unchecked")
    private void applyStarterKit(List<org.bukkit.entity.Player> players) {
        Object starterKitObj = config.get("teleport_settings.starter_kit");

        if (!(starterKitObj instanceof List)) {
            return;
        }

        List<?> starterKit = (List<?>) starterKitObj;

        if (starterKit.isEmpty()) {
            plugin.getLogger().info("[UHC Game] No starter kit items configured");
            return;
        }

        for (org.bukkit.entity.Player player : players) {
            for (Object itemObj : starterKit) {
                if (!(itemObj instanceof Map)) {
                    continue;
                }

                Map<?, ?> itemData = (Map<?, ?>) itemObj;
                String materialName = itemData.get("material").toString().replace("minecraft:", "").toUpperCase();
                int amount = 1;

                if (itemData.containsKey("amount")) {
                    amount = ((Number) itemData.get("amount")).intValue();
                }

                try {
                    Material material = Material.valueOf(materialName);
                    org.bukkit.inventory.ItemStack item = new org.bukkit.inventory.ItemStack(material, amount);
                    player.getInventory().addItem(item);
                    plugin.getLogger().info("[UHC Game] Gave " + player.getName() + " " + amount + "x " + materialName);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("[UHC Game] Invalid material in starter kit: " + materialName);
                }
            }
        }

        plugin.getLogger().info("[UHC Game] Applied starter kit to " + players.size() + " players");
    }

    private void startGameLoop() {
        gameLoop = new BukkitRunnable() {
            private long lastAnnouncementTime = 0;

            @Override
            public void run() {
                if (timer.getState() != TimerState.RUNNING) {
                    return;
                }

                long elapsed = timer.getElapsedMillis();
                long remaining = timer.getRemainingMillis();

                if (!pvpEnabled && elapsed >= pvpEnableTime) {
                    enablePvP();
                }

                if (!borderClosing && elapsed >= borderStartTime) {
                    startBorderClosing();
                }

                if (!inDeathmatch && elapsed >= deathmatchTime) {
                    startDeathmatch();
                }

                checkCustomAnnouncements(remaining);

                if (System.currentTimeMillis() - lastAnnouncementTime >= announcementInterval) {
                    announcementManager.announceTimeRemaining(TimeFormatter.formatMillis(remaining));
                    soundManager.playSound("announcement");
                    lastAnnouncementTime = System.currentTimeMillis();
                }

                if (timer.isFinished()) {
                    endGame();
                }
            }
        };

        gameLoop.runTaskTimer(plugin, 0L, 20L);
    }

    private void checkCustomAnnouncements(long remainingMillis) {
        int remainingSeconds = (int) (remainingMillis / 1000);

        for (int announcementTime : customAnnouncementTimes) {
            if (remainingSeconds <= announcementTime && !triggeredAnnouncements.contains(announcementTime)) {
                announcementManager.announceTimeRemaining(TimeFormatter.formatSeconds(announcementTime));
                triggeredAnnouncements.add(announcementTime);
            }
        }
    }

    private void enablePvP() {
        pvpEnabled = true;
        currentPhase = GamePhase.PVP_ENABLED;
        announcementManager.announcePvPEnabled();
        soundManager.playSound("pvp_enabled");
        plugin.getLogger().info("[UHC Game] PVP enabled");
    }

    private void startBorderClosing() {
        borderClosing = true;
        currentPhase = GamePhase.BORDER_CLOSING;

        int finalSize = config.getInt("world_border.final_size", 100);
        borderManager.startClosing(finalSize, borderDuration / 1000);

        announcementManager.announceBorderClosing();
        soundManager.playSound("border_closing");
        plugin.getLogger().info("[UHC Game] Border closing started");
    }

    private void startDeathmatch() {
        inDeathmatch = true;
        currentPhase = GamePhase.DEATHMATCH;

        borderManager.startClosing(0, (timer.getRemainingMillis() / 1000));

        announcementManager.announceDeathmatch();
        soundManager.playSound("deathmatch");
        plugin.getLogger().info("[UHC Game] Deathmatch started");
    }

    private void endGame() {
        currentPhase = GamePhase.FINISHED;
        actionBarManager.stop();

        if (gameLoop != null) {
            gameLoop.cancel();
        }

        announcementManager.broadcast("&4&l>> &cEL EVENTO UHC HA FINALIZADO!");
        plugin.getLogger().info("[UHC Game] Game ended");
    }

    public void stop() {
        timer.stop();
        actionBarManager.stop();

        if (gameLoop != null) {
            gameLoop.cancel();
        }

        currentPhase = GamePhase.WAITING;
        plugin.getLogger().info("[UHC Game] Game stopped");
    }

    public void pause() {
        timer.pause();
        plugin.getLogger().info("[UHC Game] Game paused");
    }

    public void resume() {
        timer.resume();
        plugin.getLogger().info("[UHC Game] Game resumed");
    }

    public void reset() {
        stop();
        timer.reset();
        borderManager.reset();
        triggeredAnnouncements.clear();
        pvpEnabled = false;
        borderClosing = false;
        inDeathmatch = false;
        plugin.getLogger().info("[UHC Game] Game reset");
    }

    public UHCTimer getTimer() {
        return timer;
    }

    public GamePhase getCurrentPhase() {
        return currentPhase;
    }

    public GameRuleManager getGameRuleManager() {
        return gameRuleManager;
    }

    public UHCConfig getConfig() {
        return config;
    }
}
