package UHCPatata.uHCManager.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.bukkit.plugin.Plugin;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class UHCConfig {
    private final Plugin plugin;
    private final File configFile;
    private final Gson gson;

    private Map<String, Object> config;

    public UHCConfig(Plugin plugin) {
        this.plugin = plugin;
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        this.configFile = new File(plugin.getDataFolder(), "uhc_config.json");

        loadOrCreateDefault();
    }

    private void loadOrCreateDefault() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        if (!configFile.exists()) {
            plugin.getLogger().info("[UHC Config] Creating default configuration file");
            createDefaultConfig();
        }

        loadConfig();
    }

    private void createDefaultConfig() {
        Map<String, Object> defaultConfig = new LinkedHashMap<>();

        defaultConfig.put("event_duration_seconds", 10800);

        Map<String, Object> worldBorder = new LinkedHashMap<>();
        worldBorder.put("initial_size", 2000);
        worldBorder.put("final_size", 100);
        worldBorder.put("nether_sync", true);
        worldBorder.put("end_sync", false);
        defaultConfig.put("world_border", worldBorder);

        Map<String, Object> playerSpread = new LinkedHashMap<>();
        playerSpread.put("enabled", true);
        playerSpread.put("spread_radius_percentage", 0.95);
        playerSpread.put("start_angle_degrees", 0.0);
        playerSpread.put("use_overworld_only", true);
        defaultConfig.put("player_spread", playerSpread);

        Map<String, Object> teleportSettings = new LinkedHashMap<>();
        teleportSettings.put("time_of_day", 0);
        teleportSettings.put("clear_inventory", true);
        teleportSettings.put("gamemode", "SURVIVAL");
        teleportSettings.put("starter_kit", new ArrayList<>());
        defaultConfig.put("teleport_settings", teleportSettings);

        Map<String, Object> timings = new LinkedHashMap<>();
        timings.put("countdown_seconds", 10);
        timings.put("announcement_interval_seconds", 1800);
        timings.put("pvp_enable_at_seconds", 10);
        timings.put("border_start_closing_at_seconds", 5400);
        timings.put("border_close_duration_seconds", 1800);
        timings.put("deathmatch_start_at_seconds", 9000);
        defaultConfig.put("timings", timings);

        List<Integer> customAnnouncements = Arrays.asList(9000, 7200, 5400, 3600, 1800, 900, 600, 300, 120, 60, 30, 10);
        defaultConfig.put("custom_announcement_times_seconds", customAnnouncements);

        Map<String, String> gameRules = new LinkedHashMap<>();
        gameRules.put("naturalRegeneration", "false");
        gameRules.put("announceAdvancements", "false");
        gameRules.put("doPatrolSpawning", "false");
        gameRules.put("randomTickSpeed", "3");
        gameRules.put("doTraderSpawning", "false");
        gameRules.put("doInsomnia", "false");
        defaultConfig.put("game_rules", gameRules);

        Map<String, Map<String, Object>> lootTables = new LinkedHashMap<>();
        Map<String, Object> ghastLoot = new LinkedHashMap<>();
        ghastLoot.put("remove_items", Collections.singletonList("minecraft:ghast_tear"));
        Map<String, Integer> addItems = new LinkedHashMap<>();
        addItems.put("minecraft:gold_ingot", 3);
        ghastLoot.put("add_items", addItems);
        lootTables.put("minecraft:entities/ghast", ghastLoot);
        defaultConfig.put("loot_tables", lootTables);

        Map<String, Object> messages = new LinkedHashMap<>();
        messages.put("countdown", "&e&lUHC comienza en {time} segundos!");
        messages.put("countdown_subtitle", "&7Preparate para la batalla");
        messages.put("start", "&a&lUHC ha comenzado! Buena suerte!");
        messages.put("start_subtitle", "&eQue comience la batalla!");
        messages.put("pvp_enabled", "&c&lPVP ACTIVADO");
        messages.put("pvp_enabled_subtitle", "&eCuidado con los demas jugadores!");
        messages.put("border_closing", "&6&lBORDE CERRANDO");
        messages.put("border_closing_subtitle", "&eEl mundo se esta reduciendo!");
        messages.put("deathmatch", "&4&lDEATHMATCH");
        messages.put("deathmatch_subtitle", "&cEl borde se cierra a 0!");
        messages.put("announcement", "&e&l>> &eTiempo restante: &f{time}");
        messages.put("teleporting", "&a&lTeletransportando...");
        messages.put("teleported", "&aHas sido teletransportado a tu posicion inicial");
        messages.put("error_no_world", "&cError: No se encontro un mundo valido");
        messages.put("error_teleport_failed", "&cError: Fallo el teletransporte");
        messages.put("actionbar_time", "&eTiempo: &f{time}");
        defaultConfig.put("messages", messages);

        Map<String, String> sounds = new LinkedHashMap<>();
        sounds.put("countdown", "minecraft:block.note_block.hat");
        sounds.put("countdown_final", "minecraft:block.note_block.pling");
        sounds.put("start", "minecraft:entity.player.levelup");
        sounds.put("pvp_enabled", "minecraft:entity.ender_dragon.growl");
        sounds.put("border_closing", "minecraft:entity.wither.spawn");
        sounds.put("deathmatch", "minecraft:entity.wither.death");
        sounds.put("announcement", "minecraft:block.note_block.bell");
        sounds.put("teleport", "minecraft:entity.enderman.teleport");
        defaultConfig.put("sounds", sounds);

        this.config = defaultConfig;
        saveConfig();
    }

    private void loadConfig() {
        try (Reader reader = new InputStreamReader(new FileInputStream(configFile), StandardCharsets.UTF_8)) {
            Type type = new TypeToken<Map<String, Object>>(){}.getType();
            this.config = gson.fromJson(reader, type);
            plugin.getLogger().info("[UHC Config] Configuration loaded successfully");
        } catch (IOException e) {
            plugin.getLogger().severe("[UHC Config] Failed to load configuration: " + e.getMessage());
            createDefaultConfig();
        }
    }

    public void saveConfig() {
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(configFile), StandardCharsets.UTF_8)) {
            gson.toJson(config, writer);
            plugin.getLogger().info("[UHC Config] Configuration saved successfully");
        } catch (IOException e) {
            plugin.getLogger().severe("[UHC Config] Failed to save configuration: " + e.getMessage());
        }
    }

    public void reloadConfig() {
        loadConfig();
    }

    public Object get(String path) {
        String[] parts = path.split("\\.");
        Object current = config;

        for (String part : parts) {
            if (current instanceof Map) {
                current = ((Map<?, ?>) current).get(part);
            } else {
                return null;
            }
        }

        return current;
    }

    @SuppressWarnings("unchecked")
    public void set(String path, Object value) {
        String[] parts = path.split("\\.");
        Map<String, Object> current = config;

        for (int i = 0; i < parts.length - 1; i++) {
            String part = parts[i];
            if (!current.containsKey(part) || !(current.get(part) instanceof Map)) {
                current.put(part, new LinkedHashMap<String, Object>());
            }
            current = (Map<String, Object>) current.get(part);
        }

        current.put(parts[parts.length - 1], value);
        saveConfig();
    }

    public int getInt(String path, int defaultValue) {
        Object value = get(path);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return defaultValue;
    }

    public long getLong(String path, long defaultValue) {
        Object value = get(path);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return defaultValue;
    }

    public double getDouble(String path, double defaultValue) {
        Object value = get(path);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return defaultValue;
    }

    public String getString(String path, String defaultValue) {
        Object value = get(path);
        return value instanceof String ? (String) value : defaultValue;
    }

    public boolean getBoolean(String path, boolean defaultValue) {
        Object value = get(path);
        return value instanceof Boolean ? (Boolean) value : defaultValue;
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> getGameRules() {
        Object rules = get("game_rules");
        if (rules instanceof Map) {
            Map<String, String> result = new LinkedHashMap<>();
            ((Map<?, ?>) rules).forEach((k, v) -> result.put(k.toString(), v.toString()));
            return result;
        }
        return new HashMap<>();
    }

    @SuppressWarnings("unchecked")
    public List<Integer> getCustomAnnouncementTimes() {
        Object times = get("custom_announcement_times_seconds");
        if (times instanceof List) {
            List<Integer> result = new ArrayList<>();
            for (Object time : (List<?>) times) {
                if (time instanceof Number) {
                    result.add(((Number) time).intValue());
                }
            }
            return result;
        }
        return new ArrayList<>();
    }

    public Map<String, Object> getConfig() {
        return config;
    }
}
