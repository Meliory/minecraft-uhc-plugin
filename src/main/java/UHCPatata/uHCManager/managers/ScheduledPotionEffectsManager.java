package UHCPatata.uHCManager.managers;

import UHCPatata.uHCManager.config.UHCConfig;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

/**
 * Manages scheduled potion effects that apply to all alive players at specific times
 */
public class ScheduledPotionEffectsManager {
    private final Plugin plugin;
    private final UHCConfig config;
    private final Set<Integer> triggeredEffects;

    public ScheduledPotionEffectsManager(Plugin plugin, UHCConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.triggeredEffects = new HashSet<>();
    }

    /**
     * Checks if any scheduled effects should be triggered at the current elapsed time
     */
    public void checkAndApplyEffects(long elapsedMillis) {
        int elapsedSeconds = (int) (elapsedMillis / 1000);

        Object effectsObj = config.get("scheduled_potion_effects");
        if (!(effectsObj instanceof List)) {
            return;
        }

        List<?> effectsList = (List<?>) effectsObj;

        for (Object effectObj : effectsList) {
            if (!(effectObj instanceof Map)) {
                continue;
            }

            Map<?, ?> effectData = (Map<?, ?>) effectObj;

            int triggerTime = ((Number) effectData.get("trigger_at_seconds")).intValue();

            // Check if we've reached the trigger time and haven't triggered it yet
            if (elapsedSeconds >= triggerTime && !triggeredEffects.contains(triggerTime)) {
                triggeredEffects.add(triggerTime);
                applyScheduledEffects(effectData);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void applyScheduledEffects(Map<?, ?> effectData) {
        Object effectsListObj = effectData.get("effects");
        if (!(effectsListObj instanceof List)) {
            return;
        }

        List<?> effectsList = (List<?>) effectsListObj;

        for (Object singleEffectObj : effectsList) {
            if (!(singleEffectObj instanceof Map)) {
                continue;
            }

            Map<?, ?> singleEffect = (Map<?, ?>) singleEffectObj;

            String effectType = singleEffect.get("type").toString();
            int durationSeconds = ((Number) singleEffect.get("duration_seconds")).intValue();
            int amplifier = ((Number) singleEffect.get("amplifier")).intValue();

            // Get optional boolean values with defaults
            Object ambientObj = singleEffect.get("ambient");
            boolean ambient = ambientObj instanceof Boolean ? (Boolean) ambientObj : false;

            Object showParticlesObj = singleEffect.get("show_particles");
            boolean showParticles = showParticlesObj instanceof Boolean ? (Boolean) showParticlesObj : true;

            Object showIconObj = singleEffect.get("show_icon");
            boolean showIcon = showIconObj instanceof Boolean ? (Boolean) showIconObj : true;

            PotionEffectType potionEffectType = PotionEffectType.getByName(effectType);
            if (potionEffectType == null) {
                plugin.getLogger().warning("[Scheduled Effects] Unknown potion effect type: " + effectType);
                continue;
            }

            PotionEffect potionEffect = new PotionEffect(
                potionEffectType,
                durationSeconds * 20, // Convert to ticks
                amplifier,
                ambient,
                showParticles,
                showIcon
            );

            // Apply to all alive players
            int playersAffected = 0;
            for (Player player : Bukkit.getOnlinePlayers()) {
                // Only apply to survival/adventure mode players (alive)
                if (player.getGameMode() == GameMode.SURVIVAL ||
                    player.getGameMode() == GameMode.ADVENTURE) {
                    player.addPotionEffect(potionEffect);
                    playersAffected++;
                }
            }

            plugin.getLogger().info("[Scheduled Effects] Applied " + effectType +
                    " to " + playersAffected + " players");
        }
    }

    /**
     * Resets the manager (called on game reset)
     */
    public void reset() {
        triggeredEffects.clear();
    }
}
