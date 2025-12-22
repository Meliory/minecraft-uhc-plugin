package UHCPatata.uHCManager.managers;

import UHCPatata.uHCManager.team.Team;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class KillTracker implements Listener {
    private final Plugin plugin;
    private final TeamManager teamManager;
    private final Map<UUID, Integer> playerKills;
    private final Map<String, Integer> teamKills;

    public KillTracker(Plugin plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
        this.playerKills = new HashMap<>();
        this.teamKills = new HashMap<>();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        Player killer = victim.getKiller();

        if (killer != null) {
            // Increment player kills
            UUID killerId = killer.getUniqueId();
            int newKillCount = playerKills.getOrDefault(killerId, 0) + 1;
            playerKills.put(killerId, newKillCount);

            plugin.getLogger().info("[Kill Tracker] " + killer.getName() + " killed " + victim.getName() +
                    " (Total kills: " + newKillCount + ")");

            // Increment team kills if killer has a team
            Team killerTeam = teamManager.getPlayerTeam(killerId);
            if (killerTeam != null) {
                String teamName = killerTeam.getName();
                int newTeamKillCount = teamKills.getOrDefault(teamName, 0) + 1;
                teamKills.put(teamName, newTeamKillCount);

                plugin.getLogger().info("[Kill Tracker] Team " + teamName + " kills: " + newTeamKillCount);
            }
        }
    }

    public int getPlayerKills(UUID playerId) {
        return playerKills.getOrDefault(playerId, 0);
    }

    public int getTeamKills(String teamName) {
        return teamKills.getOrDefault(teamName, 0);
    }

    public void reset() {
        playerKills.clear();
        teamKills.clear();
        plugin.getLogger().info("[Kill Tracker] Reset all kills");
    }
}
