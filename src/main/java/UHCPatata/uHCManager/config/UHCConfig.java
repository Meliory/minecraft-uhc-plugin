package UHCPatata.uHCManager.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.*;
import java.util.*;

public class UHCConfig {
    private final Plugin plugin;
    private final File configFile;
    private FileConfiguration config;

    public UHCConfig(Plugin plugin) {
        this.plugin = plugin;
        this.configFile = new File(plugin.getDataFolder(), "config.yml");

        loadOrCreateDefault();
    }

    private void loadOrCreateDefault() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        if (!configFile.exists()) {
            plugin.getLogger().info("[UHC Config] Creating default configuration file");
            createDefaultConfig();
        } else {
            loadConfig();
        }
    }

    private void createDefaultConfig() {
        config = new YamlConfiguration();

        // Duración del evento
        config.set("event_duration_seconds", 10800); // 03:00:00
        config.setComments("event_duration_seconds", Arrays.asList(
            "Duración total del evento UHC en segundos",
            "Por defecto: 10800 (03:00:00)"
        ));

        // World Border
        config.set("world_border.initial_size", 2000);
        config.set("world_border.final_size", 100);
        config.set("world_border.nether_sync", true);
        config.set("world_border.end_sync", false);
        config.setComments("world_border", Arrays.asList(
            "Configuración del borde del mundo",
            "initial_size: Tamaño inicial del borde en bloques",
            "final_size: Tamaño final cuando termina de cerrarse",
            "nether_sync: Si el borde del Nether se sincroniza con el Overworld",
            "end_sync: Si el borde del End se sincroniza con el Overworld"
        ));

        // Player Spread
        config.set("player_spread.enabled", true);
        config.set("player_spread.spread_radius_percentage", 0.95);
        config.set("player_spread.start_angle_degrees", 0.0);
        config.set("player_spread.use_overworld_only", true);
        config.setComments("player_spread", Arrays.asList(
            "Configuración del teletransporte inicial de jugadores",
            "enabled: Si se debe teletransportar a los jugadores al inicio",
            "spread_radius_percentage: Porcentaje del radio del borde donde se colocan (0.95 = 95%)",
            "start_angle_degrees: Ángulo inicial de rotación (0.0 = norte)",
            "use_overworld_only: Solo teletransportar en el Overworld"
        ));

        // Teleport Settings
        config.set("teleport_settings.time_of_day", 0);
        config.set("teleport_settings.clear_inventory", true);
        config.set("teleport_settings.gamemode", "SURVIVAL");
        config.set("teleport_settings.starter_kit", new ArrayList<>());
        config.setComments("teleport_settings", Arrays.asList(
            "Configuración del teletransporte inicial",
            "time_of_day: Hora del día al teletransportar (0-24000)",
            "clear_inventory: Limpiar inventario al teletransportar",
            "gamemode: Modo de juego al teletransportar",
            "starter_kit: Lista de items iniciales (formato: minecraft:item_name)"
        ));

        // Timings
        config.set("timings.countdown_seconds", 10); // 00:00:10
        config.set("timings.announcement_interval_seconds", 1800); // 00:30:00
        config.set("timings.pvp_enable_at_seconds", 10); // 00:00:10
        config.set("timings.border_start_closing_at_seconds", 5400); // 01:30:00
        config.set("timings.border_close_duration_seconds", 1800); // 00:30:00
        config.set("timings.deathmatch_start_at_seconds", 9000); // 02:30:00
        config.setComments("timings", Arrays.asList(
            "Tiempos de eventos del UHC (TODOS en segundos TRANSCURRIDOS desde el inicio)",
            "countdown_seconds: Duración de la cuenta regresiva inicial (00:00:10)",
            "announcement_interval_seconds: Intervalo entre anuncios automáticos de tiempo restante (00:30:00)",
            "pvp_enable_at_seconds: PVP se activa cuando han pasado 10 segundos (00:00:10)",
            "border_start_closing_at_seconds: Borde empieza a cerrarse a las 01:30:00 de partida",
            "border_close_duration_seconds: Duración del cierre del borde (00:30:00)",
            "deathmatch_start_at_seconds: Deathmatch empieza a las 02:30:00 de partida"
        ));

        // Custom Announcements
        config.set("custom_announcement_times_seconds", Arrays.asList(1800, 3600, 5400, 7200, 9000, 9900, 10200, 10500, 10800));
        config.setComments("custom_announcement_times_seconds", Arrays.asList(
            "Tiempos específicos para anuncios personalizados (en segundos TRANSCURRIDOS desde el inicio)",
            "El sistema anunciará cuando hayan pasado exactamente estos tiempos:",
            "1800  = 00:30:00 | 3600  = 01:00:00 | 5400  = 01:30:00 | 7200  = 02:00:00",
            "9000  = 02:30:00 | 9900  = 02:45:00 | 10200 = 02:50:00 | 10500 = 02:55:00",
            "10800 = 03:00:00 (final)"
        ));

        // Game Rules
        config.set("game_rules.naturalRegeneration", "false");
        config.set("game_rules.announceAdvancements", "false");
        config.set("game_rules.doPatrolSpawning", "false");
        config.set("game_rules.randomTickSpeed", "3");
        config.set("game_rules.doTraderSpawning", "false");
        config.set("game_rules.doInsomnia", "false");
        config.setComments("game_rules", Arrays.asList(
            "Game rules de Minecraft a aplicar en todas las dimensiones",
            "Formato: nombre_regla: valor"
        ));

        // Loot Tables
        config.set("loot_tables.minecraft:entities/ghast.remove_items", Collections.singletonList("minecraft:ghast_tear"));
        config.set("loot_tables.minecraft:entities/ghast.add_items.minecraft:gold_ingot", 3);
        config.setComments("loot_tables", Arrays.asList(
            "Modificaciones a las tablas de loot de entidades",
            "remove_items: Items a remover del drop",
            "add_items: Items a agregar (formato: nombre_item: cantidad)"
        ));

        // Messages
        config.set("messages.countdown", "&e&lUHC comienza en {time} segundos!");
        config.set("messages.countdown_subtitle", "&7Preparate para la batalla");
        config.set("messages.start", "&a&lUHC ha comenzado! Buena suerte!");
        config.set("messages.start_subtitle", "&eQue comience la batalla!");
        config.set("messages.pvp_enabled", "&c&lPVP ACTIVADO");
        config.set("messages.pvp_enabled_subtitle", "&eCuidado con los demas jugadores!");
        config.set("messages.border_closing", "&6&lBORDE CERRANDO");
        config.set("messages.border_closing_subtitle", "&eEl mundo se esta reduciendo!");
        config.set("messages.deathmatch", "&4&lDEATHMATCH");
        config.set("messages.deathmatch_subtitle", "&cEl borde se cierra a 0!");
        config.set("messages.announcement", "&e&l>> &eTiempo restante: &f{time}");
        config.set("messages.teleporting", "&a&lTeletransportando...");
        config.set("messages.teleported", "&aHas sido teletransportado a tu posicion inicial");
        config.set("messages.error_no_world", "&cError: No se encontro un mundo valido");
        config.set("messages.error_teleport_failed", "&cError: Fallo el teletransporte");
        config.set("messages.actionbar_time", "&eTiempo: &f{time}");
        config.setComments("messages", Arrays.asList(
            "Mensajes del plugin",
            "Usa códigos de color legacy: &e (amarillo), &c (rojo), &a (verde), etc.",
            "Variables disponibles: {time}"
        ));

        // Sounds
        config.set("sounds.countdown", "minecraft:block.note_block.hat");
        config.set("sounds.countdown_final", "minecraft:block.note_block.pling");
        config.set("sounds.start", "minecraft:entity.player.levelup");
        config.set("sounds.pvp_enabled", "minecraft:entity.ender_dragon.growl");
        config.set("sounds.border_closing", "minecraft:entity.wither.spawn");
        config.set("sounds.deathmatch", "minecraft:entity.wither.death");
        config.set("sounds.announcement", "minecraft:block.note_block.bell");
        config.set("sounds.teleport", "minecraft:entity.enderman.teleport");
        config.setComments("sounds", Arrays.asList(
            "Sonidos del plugin",
            "Formato: minecraft:nombre_del_sonido"
        ));

        // Dimension Closures
        config.set("dimension_closures.nether.enabled", true);
        config.set("dimension_closures.nether.close_at_seconds", 7200); // 02:00:00
        config.set("dimension_closures.end.enabled", true);
        config.setComments("dimension_closures", Arrays.asList(
            "Configuración de cierre de dimensiones",
            "nether.enabled: Si el Nether se cierra durante la partida",
            "nether.close_at_seconds: Cuándo se cierra el Nether desde el inicio (02:00:00)",
            "end.enabled: Si el End está bloqueado (no se puede acceder)"
        ));

        // Scoreboard
        config.set("scoreboard.enabled", true);
        config.set("scoreboard.title", "&6&lUHC Patata T7");
        config.set("scoreboard.team_members", "&7Equipo:");
        config.set("scoreboard.team_kills", "&eKills Equipo: &f{kills}");
        config.set("scoreboard.player_kills", "&eKills: &f{kills}");
        config.set("scoreboard.time_elapsed", "&eTiempo: &f{time}");
        config.set("scoreboard.time_remaining", "&eRestante: {time}");
        config.set("scoreboard.nether_closes", "&cNether: &f{time}");
        config.set("scoreboard.end_closes", "&5End: &f{time}");
        config.setComments("scoreboard", Arrays.asList(
            "Configuración del scoreboard",
            "enabled: Si el scoreboard está activo",
            "title: Título del scoreboard (soporta códigos de color &)",
            "Variables disponibles: {kills}, {time}",
            "Usa & para códigos de color (ejemplo: &e = amarillo, &c = rojo)"
        ));

        // Death Handling
        config.set("ban_on_death", false);
        config.set("ban_duration_minutes", 0); // 0 = permanente hasta desbanear
        config.set("ban_on_death_message", "Has sido eliminado del UHC. Podrás volver a entrar cuando termine la partida.");
        config.setComments("ban_on_death", Arrays.asList(
            "Configuración de muerte en el UHC",
            "ban_on_death: Si se debe banear al jugador al morir (true) o ponerlo en espectador (false)",
            "ban_duration_minutes: Duración del baneo en minutos (0 = permanente hasta /uhc reset)",
            "ban_on_death_message: Mensaje mostrado al jugador cuando es baneado"
        ));

        saveConfig();
    }

    private void loadConfig() {
        try {
            config = YamlConfiguration.loadConfiguration(configFile);
            plugin.getLogger().info("[UHC Config] Configuration loaded successfully");
        } catch (Exception e) {
            plugin.getLogger().severe("[UHC Config] Failed to load configuration: " + e.getMessage());
            createDefaultConfig();
        }
    }

    public void saveConfig() {
        try {
            config.save(configFile);
            plugin.getLogger().info("[UHC Config] Configuration saved successfully");
        } catch (IOException e) {
            plugin.getLogger().severe("[UHC Config] Failed to save configuration: " + e.getMessage());
        }
    }

    public void reloadConfig() {
        loadConfig();
    }

    public Object get(String path) {
        return config.get(path);
    }

    public void set(String path, Object value) {
        config.set(path, value);
        saveConfig();
    }

    public int getInt(String path, int defaultValue) {
        return config.getInt(path, defaultValue);
    }

    public long getLong(String path, long defaultValue) {
        return config.getLong(path, defaultValue);
    }

    public double getDouble(String path, double defaultValue) {
        return config.getDouble(path, defaultValue);
    }

    public String getString(String path, String defaultValue) {
        return config.getString(path, defaultValue);
    }

    public boolean getBoolean(String path, boolean defaultValue) {
        return config.getBoolean(path, defaultValue);
    }

    public Map<String, String> getGameRules() {
        Map<String, String> result = new LinkedHashMap<>();
        var section = config.getConfigurationSection("game_rules");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                result.put(key, section.getString(key));
            }
        }
        return result;
    }

    public List<Integer> getCustomAnnouncementTimes() {
        return config.getIntegerList("custom_announcement_times_seconds");
    }

    public FileConfiguration getConfig() {
        return config;
    }
}
