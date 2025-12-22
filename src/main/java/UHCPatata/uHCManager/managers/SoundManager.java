package UHCPatata.uHCManager.managers;

import UHCPatata.uHCManager.config.UHCConfig;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class SoundManager {
    private final Plugin plugin;
    private final UHCConfig config;

    public SoundManager(Plugin plugin, UHCConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void playSound(String soundKey) {
        String soundName = config.getString("sounds." + soundKey, "");
        if (soundName.isEmpty()) {
            plugin.getLogger().warning("[Sound Manager] Sound not configured: " + soundKey);
            return;
        }

        try {
            // Remove minecraft: prefix if present
            String cleanName = soundName.replace("minecraft:", "").toLowerCase();
            // Create NamespacedKey from the sound name
            NamespacedKey key = NamespacedKey.minecraft(cleanName);
            Sound sound = Registry.SOUNDS.get(key);

            if (sound == null) {
                plugin.getLogger().warning("[Sound Manager] Unknown sound: " + soundName);
                return;
            }

            for (Player player : Bukkit.getOnlinePlayers()) {
                player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
            }
            plugin.getLogger().info("[Sound Manager] Played sound: " + soundName);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("[Sound Manager] Invalid sound: " + soundName + " - " + e.getMessage());
        }
    }

    public void playSoundToAll(Sound sound, float volume, float pitch) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), sound, volume, pitch);
        }
    }

    public void playSoundToPlayer(Player player, Sound sound, float volume, float pitch) {
        player.playSound(player.getLocation(), sound, volume, pitch);
    }
}
