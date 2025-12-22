package UHCPatata.uHCManager.managers;

import UHCPatata.uHCManager.team.Team;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.*;

public class PlayerSpreadManager {
    private final Plugin plugin;

    public PlayerSpreadManager(Plugin plugin) {
        this.plugin = plugin;
    }

    public List<Location> calculateSpreadPositions(World world, int playerCount, double radius) {
        List<Location> positions = new ArrayList<>();

        if (playerCount == 0) {
            plugin.getLogger().warning("[PlayerSpread Manager] No players to spread");
            return positions;
        }

        double centerX = world.getSpawnLocation().getX();
        double centerZ = world.getSpawnLocation().getZ();

        double angleStep = 2 * Math.PI / playerCount;

        for (int i = 0; i < playerCount; i++) {
            double angle = i * angleStep;

            double x = centerX + radius * Math.cos(angle);
            double z = centerZ + radius * Math.sin(angle);

            double y = world.getHighestBlockYAt((int) x, (int) z) + 1;

            Location location = new Location(world, x, y, z);
            positions.add(location);

            plugin.getLogger().info("[PlayerSpread Manager] Position " + i +
                                  ": x=" + String.format("%.2f", x) +
                                  ", y=" + y +
                                  ", z=" + String.format("%.2f", z) +
                                  " (angle=" + String.format("%.2f", Math.toDegrees(angle)) + " degrees)");
        }

        return positions;
    }

    public void spreadPlayers(List<Player> players, World world, double spreadRadius) {
        if (players == null || players.isEmpty()) {
            plugin.getLogger().warning("[PlayerSpread Manager] No players to spread");
            return;
        }

        List<Location> positions = calculateSpreadPositions(world, players.size(), spreadRadius);

        plugin.getLogger().info("[PlayerSpread Manager] Spreading " + players.size() +
                              " players in radius " + spreadRadius);

        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            Location location = positions.get(i);

            boolean success = player.teleport(location);

            if (success) {
                plugin.getLogger().info("[PlayerSpread Manager] Teleported " + player.getName() +
                                      " to " + String.format("%.2f, %.2f, %.2f",
                                      location.getX(), location.getY(), location.getZ()));
            } else {
                plugin.getLogger().warning("[PlayerSpread Manager] Failed to teleport " + player.getName());
            }
        }

        plugin.getLogger().info("[PlayerSpread Manager] Spread completed for " + players.size() + " players");
    }

    public void spreadPlayersWithOffset(List<Player> players, World world, double spreadRadius, double startAngleDegrees) {
        if (players == null || players.isEmpty()) {
            plugin.getLogger().warning("[PlayerSpread Manager] No players to spread");
            return;
        }

        double centerX = world.getSpawnLocation().getX();
        double centerZ = world.getSpawnLocation().getZ();
        double startAngle = Math.toRadians(startAngleDegrees);
        double angleStep = 2 * Math.PI / players.size();

        plugin.getLogger().info("[PlayerSpread Manager] Spreading " + players.size() +
                              " players with start angle " + startAngleDegrees + " degrees");

        for (int i = 0; i < players.size(); i++) {
            double angle = startAngle + (i * angleStep);

            double x = centerX + spreadRadius * Math.cos(angle);
            double z = centerZ + spreadRadius * Math.sin(angle);
            int highestY = world.getHighestBlockYAt((int) x, (int) z);

            org.bukkit.block.Block blockBelow = world.getBlockAt((int) x, highestY, (int) z);

            if (blockBelow.isLiquid() || blockBelow.getType() == org.bukkit.Material.WATER) {
                blockBelow.setType(org.bukkit.Material.GRASS_BLOCK);
                plugin.getLogger().info("[PlayerSpread Manager] Placed grass block at water location: " +
                                      String.format("%.2f, %d, %.2f", x, highestY, z));
                highestY = world.getHighestBlockYAt((int) x, (int) z);
            }

            double y = highestY + 1;
            Location location = new Location(world, x, y, z);

            Player player = players.get(i);
            boolean success = player.teleport(location);

            if (success) {
                plugin.getLogger().info("[PlayerSpread Manager] Teleported " + player.getName() +
                                      " to " + String.format("%.2f, %.2f, %.2f", x, y, z) +
                                      " (angle=" + String.format("%.2f", Math.toDegrees(angle)) + " degrees)");
            } else {
                plugin.getLogger().warning("[PlayerSpread Manager] Failed to teleport " + player.getName());
            }
        }

        plugin.getLogger().info("[PlayerSpread Manager] Spread with offset completed");
    }

    public void spreadPlayersWithTeams(List<Player> players, World world, double spreadRadius, double startAngleDegrees, TeamManager teamManager) {
        if (players == null || players.isEmpty()) {
            plugin.getLogger().warning("[PlayerSpread Manager] No players to spread");
            return;
        }

        // Check if there are teams
        if (!teamManager.hasTeams()) {
            // No teams, spread players individually
            spreadPlayersWithOffset(players, world, spreadRadius, startAngleDegrees);
            return;
        }

        // Group players by teams and solo players
        Map<Team, List<Player>> teamGroups = new LinkedHashMap<>();
        List<Player> soloPlayers = new ArrayList<>();

        for (Player player : players) {
            Team team = teamManager.getPlayerTeam(player.getUniqueId());
            if (team != null) {
                teamGroups.computeIfAbsent(team, k -> new ArrayList<>()).add(player);
            } else {
                soloPlayers.add(player);
            }
        }

        // Calculate total number of "groups" (teams + solo players)
        int totalGroups = teamGroups.size() + soloPlayers.size();

        if (totalGroups == 0) {
            plugin.getLogger().warning("[PlayerSpread Manager] No groups to spread");
            return;
        }

        double centerX = world.getSpawnLocation().getX();
        double centerZ = world.getSpawnLocation().getZ();
        double startAngle = Math.toRadians(startAngleDegrees);
        double angleStep = 2 * Math.PI / totalGroups;

        plugin.getLogger().info("[PlayerSpread Manager] Spreading " + teamGroups.size() + " teams and " +
                              soloPlayers.size() + " solo players (total " + totalGroups + " groups)");

        int groupIndex = 0;

        // Spread teams
        for (Map.Entry<Team, List<Player>> entry : teamGroups.entrySet()) {
            Team team = entry.getKey();
            List<Player> teamMembers = entry.getValue();

            double angle = startAngle + (groupIndex * angleStep);
            double x = centerX + spreadRadius * Math.cos(angle);
            double z = centerZ + spreadRadius * Math.sin(angle);
            int highestY = world.getHighestBlockYAt((int) x, (int) z);

            org.bukkit.block.Block blockBelow = world.getBlockAt((int) x, highestY, (int) z);

            if (blockBelow.isLiquid() || blockBelow.getType() == org.bukkit.Material.WATER) {
                blockBelow.setType(org.bukkit.Material.GRASS_BLOCK);
                plugin.getLogger().info("[PlayerSpread Manager] Placed grass block at water location: " +
                                      String.format("%.2f, %d, %.2f", x, highestY, z));
                highestY = world.getHighestBlockYAt((int) x, (int) z);
            }

            double y = highestY + 1;
            Location location = new Location(world, x, y, z);

            plugin.getLogger().info("[PlayerSpread Manager] Teleporting team '" + team.getColoredName() +
                                  "' (" + teamMembers.size() + " members) to " +
                                  String.format("%.2f, %.2f, %.2f", x, y, z) +
                                  " (angle=" + String.format("%.2f", Math.toDegrees(angle)) + " degrees)");

            // Teleport all team members to the same location
            for (Player player : teamMembers) {
                boolean success = player.teleport(location);

                if (success) {
                    plugin.getLogger().info("[PlayerSpread Manager]   - Teleported " + player.getName());
                } else {
                    plugin.getLogger().warning("[PlayerSpread Manager]   - Failed to teleport " + player.getName());
                }
            }

            groupIndex++;
        }

        // Spread solo players
        for (Player soloPlayer : soloPlayers) {
            double angle = startAngle + (groupIndex * angleStep);
            double x = centerX + spreadRadius * Math.cos(angle);
            double z = centerZ + spreadRadius * Math.sin(angle);
            int highestY = world.getHighestBlockYAt((int) x, (int) z);

            org.bukkit.block.Block blockBelow = world.getBlockAt((int) x, highestY, (int) z);

            if (blockBelow.isLiquid() || blockBelow.getType() == org.bukkit.Material.WATER) {
                blockBelow.setType(org.bukkit.Material.GRASS_BLOCK);
                plugin.getLogger().info("[PlayerSpread Manager] Placed grass block at water location: " +
                                      String.format("%.2f, %d, %.2f", x, highestY, z));
                highestY = world.getHighestBlockYAt((int) x, (int) z);
            }

            double y = highestY + 1;
            Location location = new Location(world, x, y, z);

            boolean success = soloPlayer.teleport(location);

            if (success) {
                plugin.getLogger().info("[PlayerSpread Manager] Teleported solo player " + soloPlayer.getName() +
                                      " to " + String.format("%.2f, %.2f, %.2f", x, y, z) +
                                      " (angle=" + String.format("%.2f", Math.toDegrees(angle)) + " degrees)");
            } else {
                plugin.getLogger().warning("[PlayerSpread Manager] Failed to teleport " + soloPlayer.getName());
            }

            groupIndex++;
        }

        plugin.getLogger().info("[PlayerSpread Manager] Team-based spread completed");
    }

    public double calculateOptimalSpreadRadius(double worldBorderSize, int playerCount) {
        double usableRadius = worldBorderSize / 2.0 * 0.8;

        if (playerCount <= 1) {
            return 0;
        }

        double minSeparation = 100.0;
        double circumference = 2 * Math.PI * usableRadius;
        double separationAtRadius = circumference / playerCount;

        if (separationAtRadius < minSeparation) {
            double requiredRadius = (minSeparation * playerCount) / (2 * Math.PI);
            plugin.getLogger().info("[PlayerSpread Manager] Adjusting radius from " +
                                  String.format("%.2f", usableRadius) + " to " +
                                  String.format("%.2f", requiredRadius) +
                                  " for minimum separation of " + minSeparation + " blocks");
            return Math.min(requiredRadius, usableRadius);
        }

        return usableRadius;
    }
}
