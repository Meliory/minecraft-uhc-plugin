package UHCPatata.uHCManager.game;

import UHCPatata.uHCManager.api.ResurrectionAPI;
import UHCPatata.uHCManager.config.UHCConfig;
import UHCPatata.uHCManager.listeners.ChatListener;
import UHCPatata.uHCManager.listeners.DeathMemorialListener;
import UHCPatata.uHCManager.listeners.DeathGameModeListener;
import UHCPatata.uHCManager.listeners.PvPListener;
import UHCPatata.uHCManager.listeners.TotemUseListener;
import UHCPatata.uHCManager.managers.*;
import UHCPatata.uHCManager.timer.UHCTimer;
import UHCPatata.uHCManager.timer.TimerState;
import UHCPatata.uHCManager.utils.TimeFormatter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Duration;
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
    private final TeamManager teamManager;
    private final KillTracker killTracker;
    private final UHCScoreboardManager scoreboardManager;
    private final DimensionManager dimensionManager;
    private final WinnerDetectionManager winnerDetectionManager;
    private final LimboManager limboManager;
    private final ResurrectionManager resurrectionManager;
    private final DeathGameModeListener deathGameModeListener;
    private final TotemUseListener totemUseListener;
    private final ScheduledPotionEffectsManager potionEffectsManager;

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

    // Dimension closure settings
    private boolean netherClosureEnabled;
    private long netherClosureTime;
    private boolean netherClosed;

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
        this.teamManager = new TeamManager(plugin);
        this.killTracker = new KillTracker(plugin, teamManager);
        this.scoreboardManager = new UHCScoreboardManager(plugin, config, teamManager, killTracker);

        boolean endBlocked = config.getBoolean("dimension_closures.end.enabled", true);
        this.dimensionManager = new DimensionManager(plugin, endBlocked);
        this.winnerDetectionManager = new WinnerDetectionManager(plugin, teamManager);

        // Initialize resurrection system
        this.limboManager = new LimboManager(plugin, config);
        this.resurrectionManager = new ResurrectionManager(plugin, config, limboManager, teamManager, winnerDetectionManager);
        this.resurrectionManager.setScoreboardManager(scoreboardManager); // Connect scoreboard manager
        this.deathGameModeListener = new DeathGameModeListener(plugin, this, config, limboManager);
        this.totemUseListener = new TotemUseListener(plugin, resurrectionManager);
        this.potionEffectsManager = new ScheduledPotionEffectsManager(plugin, config);

        // Initialize public API
        ResurrectionAPI.initialize(resurrectionManager);

        this.currentPhase = GamePhase.WAITING;
        this.triggeredAnnouncements = new HashSet<>();

        loadConfiguration();
        setupLootTables();
        registerListeners();
    }

    private void registerListeners() {
        plugin.getServer().getPluginManager().registerEvents(new ChatListener(teamManager), plugin);
        plugin.getServer().getPluginManager().registerEvents(new DeathMemorialListener(plugin), plugin);
        plugin.getServer().getPluginManager().registerEvents(new PvPListener(this), plugin);
        plugin.getServer().getPluginManager().registerEvents(dimensionManager, plugin);
        plugin.getServer().getPluginManager().registerEvents(winnerDetectionManager, plugin);
        plugin.getServer().getPluginManager().registerEvents(killTracker, plugin);
        plugin.getServer().getPluginManager().registerEvents(deathGameModeListener, plugin);

        // Register resurrection system listeners
        plugin.getServer().getPluginManager().registerEvents(limboManager, plugin);
        plugin.getServer().getPluginManager().registerEvents(totemUseListener, plugin);

        // Set winner callback
        winnerDetectionManager.setWinnerCallback(this::announceWinner);

        plugin.getLogger().info("[UHC Game] Listeners registered");
    }

    private void loadConfiguration() {
        countdownSeconds = config.getInt("timings.countdown_seconds", 10);
        pvpEnableTime = config.getLong("timings.pvp_enable_at_seconds", 10) * 1000;
        borderStartTime = config.getLong("timings.border_start_closing_at_seconds", 5400) * 1000;
        borderDuration = config.getLong("timings.border_close_duration_seconds", 1800) * 1000;
        deathmatchTime = config.getLong("timings.deathmatch_start_at_seconds", 9000) * 1000;
        announcementInterval = config.getLong("timings.announcement_interval_seconds", 1800) * 1000;
        customAnnouncementTimes = config.getCustomAnnouncementTimes();

        // Dimension closure settings
        netherClosureEnabled = config.getBoolean("dimension_closures.nether.enabled", false);
        netherClosureTime = config.getLong("dimension_closures.nether.close_at_seconds", 7200) * 1000;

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

        // Reload configuration
        config.reloadConfig();
        plugin.getLogger().info("[UHC Game] Configuration reloaded");

        // Reload configuration values after config reload
        loadConfiguration();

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
            // Set to adventure mode
            player.setGameMode(org.bukkit.GameMode.ADVENTURE);

            // Add immobility effects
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

            // Add saturation and regeneration
            player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                org.bukkit.potion.PotionEffectType.SATURATION,
                (countdownSeconds + 2) * 20,
                255,
                false,
                false,
                false
            ));
            player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                org.bukkit.potion.PotionEffectType.REGENERATION,
                (countdownSeconds + 2) * 20,
                255,
                false,
                false,
                false
            ));

            // Set food level and saturation to max
            player.setFoodLevel(20);
            player.setSaturation(20.0f);
            player.setHealth(20.0);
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
            player.removePotionEffect(org.bukkit.potion.PotionEffectType.SATURATION);
            player.removePotionEffect(org.bukkit.potion.PotionEffectType.REGENERATION);

            // Set to survival mode
            player.setGameMode(org.bukkit.GameMode.SURVIVAL);
        }
        plugin.getLogger().info("[UHC Game] Countdown effects removed and players set to survival");
    }

    private void startMainGame() {
        currentPhase = GamePhase.GRACE_PERIOD;
        pvpEnabled = false;
        borderClosing = false;
        inDeathmatch = false;
        triggeredAnnouncements.clear();

        // Refresh all scoreboard teams to ensure colors are applied correctly in tab list
        teamManager.refreshAllScoreboardTeams();

        timer.start();
        announcementManager.announceStart();
        soundManager.playSound("start");

        actionBarManager.start(() -> actionBarManager.updateActionBar(timer.getRemainingMillis()));

        // Start scoreboard if enabled
        if (config.getBoolean("scoreboard.enabled", true)) {
            // Set dimension closure times in scoreboard
            Long netherTime = netherClosureEnabled ? netherClosureTime : null;
            scoreboardManager.setDimensionClosureTimes(netherTime, null);
            scoreboardManager.start();
        }

        // Start winner detection
        winnerDetectionManager.startTracking();

        // Reset kill tracker
        killTracker.reset();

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

        // Apply difficulty to all worlds
        String difficultyStr = config.getString("teleport_settings.difficulty", "HARD");
        try {
            org.bukkit.Difficulty difficulty = org.bukkit.Difficulty.valueOf(difficultyStr.toUpperCase());
            for (org.bukkit.World world : plugin.getServer().getWorlds()) {
                world.setDifficulty(difficulty);
            }
            plugin.getLogger().info("[UHC Game] Set difficulty to: " + difficulty + " in all worlds");
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("[UHC Game] Invalid difficulty: " + difficultyStr + ", using HARD");
            for (org.bukkit.World world : plugin.getServer().getWorlds()) {
                world.setDifficulty(org.bukkit.Difficulty.HARD);
            }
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

        playerSpreadManager.spreadPlayersWithTeams(onlinePlayers, targetWorld, spreadRadius, startAngle, teamManager);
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

                // Update scoreboard with time
                scoreboardManager.updateWithTime(elapsed, remaining);

                if (!pvpEnabled && elapsed >= pvpEnableTime) {
                    enablePvP();
                }

                if (!borderClosing && elapsed >= borderStartTime) {
                    startBorderClosing();
                }

                if (!inDeathmatch && elapsed >= deathmatchTime) {
                    startDeathmatch();
                }

                // Check if Nether should be closed
                if (netherClosureEnabled && !netherClosed && elapsed >= netherClosureTime) {
                    closeNether();
                }

                checkCustomAnnouncements(elapsed);

                // Check and apply scheduled potion effects
                potionEffectsManager.checkAndApplyEffects(elapsed);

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

    private void checkCustomAnnouncements(long elapsedMillis) {
        int elapsedSeconds = (int) (elapsedMillis / 1000);

        for (int announcementTime : customAnnouncementTimes) {
            if (elapsedSeconds >= announcementTime && !triggeredAnnouncements.contains(announcementTime)) {
                long remaining = timer.getRemainingMillis();
                announcementManager.announceTimeRemaining(TimeFormatter.formatMillis(remaining));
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

    private void closeNether() {
        netherClosed = true;
        dimensionManager.closeNether();
        String message = config.getString("messages.nether_closed", "&c&l>> &cEL NETHER HA SIDO CERRADO!");
        announcementManager.broadcast(message);
        plugin.getLogger().info("[UHC Game] Nether closed");
    }

    private void announceWinner(String winnerName, boolean isTeam) {
        // Stop the game
        currentPhase = GamePhase.FINISHED;
        actionBarManager.stop();
        scoreboardManager.freeze(); // Freeze instead of stop
        winnerDetectionManager.stopTracking();

        if (gameLoop != null) {
            gameLoop.cancel();
        }

        // Remove all players from LIMBO and set them to spectator
        handleLimboPlayersOnGameEnd();

        // Announce winner with title
        String title;
        String subtitle;
        String broadcast;

        if (isTeam) {
            title = config.getString("messages.team_winner_title", "&6&lEQUIPO GANADOR");
            subtitle = config.getString("messages.team_winner_subtitle", "{winner}").replace("{winner}", winnerName);
            broadcast = config.getString("messages.team_winner_broadcast", "&6&l>> EQUIPO GANADOR: {winner}").replace("{winner}", winnerName);
        } else {
            title = config.getString("messages.individual_winner_title", "&6&lGANADOR");
            subtitle = config.getString("messages.individual_winner_subtitle", "&e{winner}").replace("{winner}", winnerName);
            broadcast = config.getString("messages.individual_winner_broadcast", "&6&l>> GANADOR: {winner}").replace("{winner}", winnerName);
        }

        // Convert color codes
        title = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand().serialize(
            net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize(title)
        );
        subtitle = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand().serialize(
            net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize(subtitle)
        );

        for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
            player.showTitle(Title.title(
                Component.text(title),
                Component.text(subtitle),
                Title.Times.times(
                    Duration.ofMillis(500),
                    Duration.ofSeconds(5),
                    Duration.ofSeconds(1)
                )
            ));
        }

        // Broadcast message
        announcementManager.broadcast(broadcast);

        // Launch fireworks
        launchFireworks();

        // Teleport spectators to a winner
        teleportSpectatorsToWinner();

        plugin.getLogger().info("[UHC Game] Winner announced: " + winnerName + " (Team: " + isTeam + ")");
    }

    private void launchFireworks() {
        for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
            org.bukkit.Location loc = player.getLocation();

            // Launch 5 fireworks
            for (int i = 0; i < 5; i++) {
                new org.bukkit.scheduler.BukkitRunnable() {
                    @Override
                    public void run() {
                        org.bukkit.entity.Firework firework = (org.bukkit.entity.Firework) loc.getWorld()
                            .spawnEntity(loc, org.bukkit.entity.EntityType.FIREWORK_ROCKET);

                        org.bukkit.inventory.meta.FireworkMeta meta = firework.getFireworkMeta();

                        // Random colors
                        org.bukkit.Color[] colors = {
                            org.bukkit.Color.RED,
                            org.bukkit.Color.YELLOW,
                            org.bukkit.Color.LIME,
                            org.bukkit.Color.AQUA,
                            org.bukkit.Color.FUCHSIA
                        };

                        org.bukkit.FireworkEffect.Type[] types = {
                            org.bukkit.FireworkEffect.Type.BALL,
                            org.bukkit.FireworkEffect.Type.BALL_LARGE,
                            org.bukkit.FireworkEffect.Type.STAR,
                            org.bukkit.FireworkEffect.Type.BURST
                        };

                        Random random = new Random();

                        org.bukkit.FireworkEffect effect = org.bukkit.FireworkEffect.builder()
                            .withColor(colors[random.nextInt(colors.length)])
                            .withFade(colors[random.nextInt(colors.length)])
                            .with(types[random.nextInt(types.length)])
                            .trail(random.nextBoolean())
                            .flicker(random.nextBoolean())
                            .build();

                        meta.addEffect(effect);
                        meta.setPower(1);
                        firework.setFireworkMeta(meta);
                    }
                }.runTaskLater(plugin, i * 10L);
            }
        }

        plugin.getLogger().info("[UHC Game] Fireworks launched");
    }

    private void endGame() {
        currentPhase = GamePhase.FINISHED;
        actionBarManager.stop();
        scoreboardManager.freeze(); // Freeze instead of stop
        winnerDetectionManager.stopTracking();

        if (gameLoop != null) {
            gameLoop.cancel();
        }

        String message = config.getString("messages.game_ended", "&4&l>> &cEL EVENTO UHC HA FINALIZADO!");
        announcementManager.broadcast(message);
        plugin.getLogger().info("[UHC Game] Game ended");
    }

    public void stop() {
        timer.stop();
        actionBarManager.stop();
        scoreboardManager.stop();
        winnerDetectionManager.stopTracking();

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
        deathGameModeListener.reset();
        teamManager.clearAllScoreboardTeamMembers();
        potionEffectsManager.reset();
        triggeredAnnouncements.clear();
        pvpEnabled = false;
        borderClosing = false;
        inDeathmatch = false;
        netherClosed = false;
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

    public TeamManager getTeamManager() {
        return teamManager;
    }

    public PlayerSpreadManager getPlayerSpreadManager() {
        return playerSpreadManager;
    }

    public boolean isPvPEnabled() {
        return pvpEnabled;
    }

    /**
     * Handles all LIMBO players when the game ends
     * Removes them from LIMBO and sets them to spectator
     */
    private void handleLimboPlayersOnGameEnd() {
        org.bukkit.World overworld = plugin.getServer().getWorld("world");
        if (overworld == null) {
            plugin.getLogger().warning("[UHC Game] Cannot find overworld for LIMBO cleanup");
            return;
        }

        org.bukkit.Location spawn = new org.bukkit.Location(overworld, 0.5, overworld.getHighestBlockYAt(0, 0) + 1, 0.5);

        // Get all players in LIMBO before clearing
        java.util.Set<java.util.UUID> limboPlayers = new java.util.HashSet<>(limboManager.getPlayersInLimbo());

        plugin.getLogger().info("[UHC Game] Processing " + limboPlayers.size() + " LIMBO players");

        for (java.util.UUID playerId : limboPlayers) {
            org.bukkit.entity.Player player = plugin.getServer().getPlayer(playerId);
            if (player != null && player.isOnline()) {
                plugin.getLogger().info("[UHC Game] Teleporting LIMBO player: " + player.getName());

                // Teleport to spawn and set to spectator
                player.teleportAsync(spawn).thenAccept(success -> {
                    if (success) {
                        player.setGameMode(org.bukkit.GameMode.SPECTATOR);
                        plugin.getLogger().info("[UHC Game] " + player.getName() + " set to spectator");
                    } else {
                        plugin.getLogger().warning("[UHC Game] Failed to teleport " + player.getName());
                    }
                });
            }
        }

        // Clear LIMBO after teleporting everyone
        new BukkitRunnable() {
            @Override
            public void run() {
                limboManager.clearLimbo();
                plugin.getLogger().info("[UHC Game] LIMBO cleared");
            }
        }.runTaskLater(plugin, 20L); // Wait 1 second
    }

    /**
     * Teleports all spectators to a random winner
     */
    private void teleportSpectatorsToWinner() {
        // Wait 3 seconds before teleporting to ensure everyone is in spectator mode
        new BukkitRunnable() {
            @Override
            public void run() {
                // Find a winner (any active player in survival/adventure mode)
                org.bukkit.entity.Player winner = null;
                for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
                    if (player.getGameMode() == org.bukkit.GameMode.SURVIVAL ||
                        player.getGameMode() == org.bukkit.GameMode.ADVENTURE) {
                        winner = player;
                        break;
                    }
                }

                if (winner == null) {
                    plugin.getLogger().warning("[UHC Game] No winner found to teleport spectators");
                    return;
                }

                org.bukkit.Location winnerLocation = winner.getLocation();
                plugin.getLogger().info("[UHC Game] Teleporting spectators to winner: " + winner.getName());

                // Teleport all spectators to the winner
                for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
                    if (player.getGameMode() == org.bukkit.GameMode.SPECTATOR) {
                        player.teleportAsync(winnerLocation);
                        plugin.getLogger().info("[UHC Game] Teleported " + player.getName() + " to winner");
                    }
                }
            }
        }.runTaskLater(plugin, 60L); // Wait 3 seconds
    }
}
