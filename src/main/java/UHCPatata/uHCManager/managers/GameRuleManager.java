package UHCPatata.uHCManager.managers;

import org.bukkit.GameRule;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

import java.util.Map;

public class GameRuleManager {
    private final Plugin plugin;
    private final Server server;

    public GameRuleManager(Plugin plugin) {
        this.plugin = plugin;
        this.server = plugin.getServer();
    }

    public void applyGameRules(Map<String, String> gameRules) {
        if (gameRules == null || gameRules.isEmpty()) {
            plugin.getLogger().warning("[GameRule Manager] No game rules to apply");
            return;
        }

        for (World world : server.getWorlds()) {
            applyGameRulesToWorld(world, gameRules);
        }

        plugin.getLogger().info("[GameRule Manager] Applied " + gameRules.size() + " game rules to all dimensions");
    }

    public void applyGameRulesToWorld(World world, Map<String, String> gameRules) {
        int applied = 0;
        int failed = 0;

        for (Map.Entry<String, String> entry : gameRules.entrySet()) {
            String ruleName = entry.getKey();
            String value = entry.getValue();

            if (setGameRule(world, ruleName, value)) {
                applied++;
            } else {
                failed++;
            }
        }

        plugin.getLogger().info("[GameRule Manager] World " + world.getName() + ": " +
                              applied + " applied, " + failed + " failed");
    }

    @SuppressWarnings("unchecked")
    private boolean setGameRule(World world, String ruleName, String value) {
        try {
            // Convert to snake_case if needed (e.g., doMobSpawning -> do_mob_spawning)
            String snakeCaseRuleName = ruleName.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
            NamespacedKey key = NamespacedKey.minecraft(snakeCaseRuleName);
            GameRule<?> gameRule = Registry.GAME_RULE.get(key);

            if (gameRule == null) {
                plugin.getLogger().warning("[GameRule Manager] Unknown game rule: " + ruleName);
                return false;
            }

            if (gameRule.getType() == Boolean.class) {
                world.setGameRule((GameRule<Boolean>) gameRule, Boolean.parseBoolean(value));
            } else if (gameRule.getType() == Integer.class) {
                world.setGameRule((GameRule<Integer>) gameRule, Integer.parseInt(value));
            } else {
                plugin.getLogger().warning("[GameRule Manager] Unsupported type for: " + ruleName);
                return false;
            }

            plugin.getLogger().info("[GameRule Manager] Set " + ruleName + " = " + value + " in " + world.getName());
            return true;

        } catch (Exception e) {
            plugin.getLogger().warning("[GameRule Manager] Failed to set " + ruleName + ": " + e.getMessage());
            return false;
        }
    }

    public void setGameRule(String ruleName, String value) {
        for (World world : server.getWorlds()) {
            setGameRule(world, ruleName, value);
        }
    }
}
