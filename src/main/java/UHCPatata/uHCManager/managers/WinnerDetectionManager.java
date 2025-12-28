package UHCPatata.uHCManager.managers;

import UHCPatata.uHCManager.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.Plugin;

import java.util.*;

public class WinnerDetectionManager implements Listener {
    private final Plugin plugin;
    private final TeamManager teamManager;
    private final Set<UUID> activePlayers;
    private boolean gameActive = false;
    private WinnerCallback winnerCallback;

    public WinnerDetectionManager(Plugin plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
        this.activePlayers = new HashSet<>();
    }

    public void startTracking() {
        // Register all online survival players as active
        activePlayers.clear();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE) {
                activePlayers.add(player.getUniqueId());
            }
        }

        gameActive = true;
        plugin.getLogger().info("[Winner Detection] Started tracking " + activePlayers.size() + " active players");
    }

    public void stopTracking() {
        gameActive = false;
        activePlayers.clear();
        plugin.getLogger().info("[Winner Detection] Stopped tracking");
    }

    public void setWinnerCallback(WinnerCallback callback) {
        this.winnerCallback = callback;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!gameActive) {
            return;
        }

        Player deadPlayer = event.getPlayer();
        activePlayers.remove(deadPlayer.getUniqueId());

        plugin.getLogger().info("[Winner Detection] Player died: " + deadPlayer.getName() +
                              ". Active players: " + activePlayers.size());

        checkForWinner();
    }

    private void checkForWinner() {
        if (!gameActive || activePlayers.isEmpty()) {
            return;
        }

        // Check if there are teams
        if (teamManager.hasTeams()) {
            checkTeamWinner();
        } else {
            checkIndividualWinner();
        }
    }

    private void checkIndividualWinner() {
        if (activePlayers.size() == 1) {
            UUID winnerUUID = activePlayers.iterator().next();
            Player winner = Bukkit.getPlayer(winnerUUID);

            if (winner != null) {
                declareWinner(winner.getName(), null);
            }
        }
    }

    private void checkTeamWinner() {
        // Count how many teams still have alive players
        Map<Team, Integer> aliveTeamCounts = new HashMap<>();

        for (UUID playerId : activePlayers) {
            Team team = teamManager.getPlayerTeam(playerId);

            if (team != null) {
                aliveTeamCounts.put(team, aliveTeamCounts.getOrDefault(team, 0) + 1);
            }
        }

        // If only one team remains, they win
        if (aliveTeamCounts.size() == 1) {
            Team winningTeam = aliveTeamCounts.keySet().iterator().next();
            declareWinner(null, winningTeam);
        }
    }

    private void declareWinner(String playerName, Team team) {
        gameActive = false;

        if (team != null) {
            plugin.getLogger().info("[Winner Detection] Team winner: " + team.getName());

            if (winnerCallback != null) {
                winnerCallback.onWinner(team.getColoredName(), true);
            }
        } else if (playerName != null) {
            plugin.getLogger().info("[Winner Detection] Individual winner: " + playerName);

            if (winnerCallback != null) {
                winnerCallback.onWinner(playerName, false);
            }
        }
    }

    public int getActivePlayerCount() {
        return activePlayers.size();
    }

    public Set<UUID> getActivePlayers() {
        return new HashSet<>(activePlayers);
    }

    /**
     * Adds a player back to the active players list
     * Used when a player is resurrected
     */
    public void revivePlayer(UUID playerId) {
        if (!gameActive) {
            plugin.getLogger().warning("[Winner Detection] Cannot revive player - game is not active");
            return;
        }

        activePlayers.add(playerId);
        plugin.getLogger().info("[Winner Detection] Player revived and added back to active players. Active: " + activePlayers.size());
    }

    @FunctionalInterface
    public interface WinnerCallback {
        void onWinner(String winnerName, boolean isTeam);
    }
}
