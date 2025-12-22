package UHCPatata.uHCManager.managers;

import UHCPatata.uHCManager.config.UHCConfig;
import UHCPatata.uHCManager.team.Team;
import UHCPatata.uHCManager.utils.TimeFormatter;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.*;

import java.util.*;

public class UHCScoreboardManager {
    private final Plugin plugin;
    private final UHCConfig config;
    private final TeamManager teamManager;
    private final KillTracker killTracker;
    private final Map<UUID, Scoreboard> playerScoreboards;
    private BukkitRunnable updateTask;
    private boolean frozen = false;
    private boolean healthObjectiveCreated = false;

    private long lastElapsed = 0;
    private long lastRemaining = 0;

    // Dimension closure times
    private Long netherCloseTime = null;
    private Long endCloseTime = null;

    public UHCScoreboardManager(Plugin plugin, UHCConfig config, TeamManager teamManager, KillTracker killTracker) {
        this.plugin = plugin;
        this.config = config;
        this.teamManager = teamManager;
        this.killTracker = killTracker;
        this.playerScoreboards = new HashMap<>();
    }

    public void setDimensionClosureTimes(Long netherTime, Long endTime) {
        this.netherCloseTime = netherTime;
        this.endCloseTime = endTime;
    }

    public void start() {
        frozen = false;

        // Create health objective in main scoreboard for tab list
        createHealthObjective();

        // Create scoreboards for all online players
        for (Player player : Bukkit.getOnlinePlayers()) {
            createScoreboard(player);
        }

        // Start update task (every 20 ticks = 1 second)
        updateTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!frozen) {
                    updateAllScoreboards();
                }
            }
        };
        updateTask.runTaskTimer(plugin, 0L, 20L);

        plugin.getLogger().info("[Scoreboard] Started");
    }

    private void createHealthObjective() {
        // Only create once, never remove
        if (healthObjectiveCreated) {
            return;
        }

        Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();

        // Check if health objective already exists
        Objective existingHealth = mainScoreboard.getObjective("health");
        if (existingHealth != null) {
            healthObjectiveCreated = true;
            plugin.getLogger().info("[Scoreboard] Health objective already exists, skipping creation");
            return;
        }

        // Create health objective for tab list
        Objective healthObjective = mainScoreboard.registerNewObjective("health", Criteria.HEALTH,
                ChatColor.RED + "❤");
        healthObjective.setDisplaySlot(DisplaySlot.PLAYER_LIST);
        healthObjective.setRenderType(RenderType.HEARTS);

        healthObjectiveCreated = true;
        plugin.getLogger().info("[Scoreboard] Health objective created in main scoreboard");
    }

    public void stop() {
        if (updateTask != null) {
            updateTask.cancel();
        }

        frozen = false;
        playerScoreboards.clear();
        plugin.getLogger().info("[Scoreboard] Stopped");
    }

    public void freeze() {
        frozen = true;
        plugin.getLogger().info("[Scoreboard] Frozen");
    }

    public void createScoreboard(Player player) {
        Scoreboard scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();

        // Create objective with blank number format to hide scores
        Objective objective = scoreboard.registerNewObjective("uhc", Criteria.DUMMY,
                ChatColor.translateAlternateColorCodes('&',
                        config.getString("scoreboard.title", "§6§lUHC Patata")));

        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.setRenderType(RenderType.INTEGER);

        // Copy teams from main scoreboard to this player's scoreboard
        copyTeamsToScoreboard(scoreboard);

        playerScoreboards.put(player.getUniqueId(), scoreboard);
        player.setScoreboard(scoreboard);

        updatePlayerScoreboard(player);
    }

    private void copyTeamsToScoreboard(Scoreboard scoreboard) {
        // Get main scoreboard teams
        Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();

        for (org.bukkit.scoreboard.Team mainTeam : mainScoreboard.getTeams()) {
            // Create team in player's scoreboard
            org.bukkit.scoreboard.Team team = scoreboard.getTeam(mainTeam.getName());
            if (team == null) {
                team = scoreboard.registerNewTeam(mainTeam.getName());
            }

            // Copy team properties
            team.setColor(mainTeam.getColor());
            team.setPrefix(mainTeam.getPrefix());
            team.setSuffix(mainTeam.getSuffix());
            team.setDisplayName(mainTeam.getDisplayName());
            team.setOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY,
                    mainTeam.getOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY));
            team.setOption(org.bukkit.scoreboard.Team.Option.COLLISION_RULE,
                    mainTeam.getOption(org.bukkit.scoreboard.Team.Option.COLLISION_RULE));

            // Copy team members
            for (String entry : mainTeam.getEntries()) {
                team.addEntry(entry);
            }
        }
    }

    public void removeScoreboard(Player player) {
        playerScoreboards.remove(player.getUniqueId());
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    private void updateAllScoreboards() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            updatePlayerScoreboard(player);
        }
    }

    public void updatePlayerScoreboard(Player player) {
        updatePlayerScoreboard(player, lastElapsed, lastRemaining);
    }

    public void updateWithTime(long elapsedMillis, long remainingMillis) {
        lastElapsed = elapsedMillis;
        lastRemaining = remainingMillis;

        for (Player player : Bukkit.getOnlinePlayers()) {
            updatePlayerScoreboard(player, elapsedMillis, remainingMillis);
        }
    }

    public void updatePlayerScoreboard(Player player, long elapsedMillis, long remainingMillis) {
        Scoreboard scoreboard = playerScoreboards.get(player.getUniqueId());

        if (scoreboard == null) {
            return;
        }

        Objective objective = scoreboard.getObjective("uhc");
        if (objective == null) {
            return;
        }

        // Clear all existing scores
        for (String entry : scoreboard.getEntries()) {
            scoreboard.resetScores(entry);
        }

        int line = 15;

        // Get player's team
        Team team = teamManager.getPlayerTeam(player.getUniqueId());

        if (team != null && teamManager.hasTeams()) {
            // Blank line
            setScore(objective, " ", line--);

            // Team name
            String teamLine = team.getColor() + ChatColor.BOLD.toString() + team.getName();
            setScore(objective, teamLine, line--);

            // Team members with health
            List<UUID> teammates = team.getMembers();
            if (!teammates.isEmpty()) {
                String teamMembersText = config.getString("scoreboard.team_members", "§7Equipo:");
                setScore(objective, ChatColor.translateAlternateColorCodes('&', teamMembersText), line--);

                for (UUID teammateId : teammates) {
                    // Don't show own health
                    if (teammateId.equals(player.getUniqueId())) {
                        continue;
                    }

                    Player teammate = Bukkit.getPlayer(teammateId);

                    if (teammate != null && teammate.isOnline()) {
                        double health = teammate.getHealth();
                        int healthPoints = (int) Math.ceil(health); // Health x1 (20 = 10 hearts)

                        String heartSymbol = ChatColor.RED + "❤";
                        String memberLine = ChatColor.GRAY + "  → " +
                                team.getColor() + teammate.getName() +
                                ChatColor.GRAY + " " + heartSymbol + " " +
                                ChatColor.WHITE + healthPoints;

                        setScore(objective, memberLine, line--);
                    } else {
                        // Offline or dead teammate
                        String memberLine = ChatColor.GRAY + "  → " +
                                ChatColor.DARK_GRAY + Bukkit.getOfflinePlayer(teammateId).getName() +
                                ChatColor.DARK_RED + " ☠";

                        setScore(objective, memberLine, line--);
                    }
                }
            }

            // Blank line
            setScore(objective, "  ", line--);

            // Team kills
            int tKills = killTracker.getTeamKills(team.getName());
            String teamKillsText = config.getString("scoreboard.team_kills", "§eKills Equipo: §f{kills}");
            teamKillsText = ChatColor.translateAlternateColorCodes('&', teamKillsText.replace("{kills}", String.valueOf(tKills)));
            setScore(objective, teamKillsText, line--);
        }

        // Player kills
        int pKills = killTracker.getPlayerKills(player.getUniqueId());
        String playerKillsText = config.getString("scoreboard.player_kills", "§eKills: §f{kills}");
        playerKillsText = ChatColor.translateAlternateColorCodes('&', playerKillsText.replace("{kills}", String.valueOf(pKills)));
        setScore(objective, playerKillsText, line--);

        // Blank line
        setScore(objective, "   ", line--);

        // Time information
        if (elapsedMillis > 0) {
            String elapsedTime = TimeFormatter.formatMillis(elapsedMillis);
            String elapsedText = config.getString("scoreboard.time_elapsed", "§eTiempo: §f{time}");
            elapsedText = ChatColor.translateAlternateColorCodes('&', elapsedText.replace("{time}", elapsedTime));
            setScore(objective, elapsedText, line--);
        }

        if (remainingMillis > 0) {
            String remainingTime = TimeFormatter.formatMillis(remainingMillis);
            ChatColor timeColor = getTimeColor(remainingMillis);
            String remainingText = config.getString("scoreboard.time_remaining", "§eRestante: {time}");
            remainingText = ChatColor.translateAlternateColorCodes('&', remainingText.replace("{time}", timeColor + remainingTime));
            setScore(objective, remainingText, line--);
        }

        // Dimension closure times
        if (netherCloseTime != null && elapsedMillis < netherCloseTime) {
            long netherRemaining = netherCloseTime - elapsedMillis;
            String netherTime = TimeFormatter.formatMillis(netherRemaining);
            String netherText = config.getString("scoreboard.nether_closes", "§cNether: §f{time}");
            netherText = ChatColor.translateAlternateColorCodes('&', netherText.replace("{time}", netherTime));
            setScore(objective, netherText, line--);
        }

        if (endCloseTime != null && elapsedMillis < endCloseTime) {
            long endRemaining = endCloseTime - elapsedMillis;
            String endTime = TimeFormatter.formatMillis(endRemaining);
            String endText = config.getString("scoreboard.end_closes", "§5End: §f{time}");
            endText = ChatColor.translateAlternateColorCodes('&', endText.replace("{time}", endTime));
            setScore(objective, endText, line--);
        }
    }

    private void setScore(Objective objective, String entry, int score) {
        // Ensure unique entries by appending invisible color codes if needed
        String uniqueEntry = entry;
        int attempt = 0;
        while (objective.getScore(uniqueEntry).isScoreSet() && attempt < 10) {
            uniqueEntry = entry + ChatColor.values()[attempt % ChatColor.values().length].toString() + ChatColor.RESET;
            attempt++;
        }
        Score scoreObj = objective.getScore(uniqueEntry);
        scoreObj.setScore(score);
        // Hide the number by setting blank number format
        scoreObj.numberFormat(NumberFormat.blank());
    }

    private ChatColor getTimeColor(long remainingMillis) {
        long remainingSeconds = remainingMillis / 1000;

        if (remainingSeconds < 60) {
            return ChatColor.RED;
        } else if (remainingSeconds < 300) {
            return ChatColor.GOLD;
        } else {
            return ChatColor.WHITE;
        }
    }
}
