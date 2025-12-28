package UHCPatata.uHCManager.managers;

import UHCPatata.uHCManager.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scoreboard.Scoreboard;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class TeamManager {
    private final Plugin plugin;
    private final File teamsFile;
    private FileConfiguration teamsConfig;
    private final Map<String, Team> teams;
    private final Scoreboard scoreboard;

    public TeamManager(Plugin plugin) {
        this.plugin = plugin;
        this.teamsFile = new File(plugin.getDataFolder(), "teams.yml");
        this.teams = new LinkedHashMap<>();
        this.scoreboard = Bukkit.getScoreboardManager().getMainScoreboard();

        loadTeams();
    }

    private void loadTeams() {
        if (!teamsFile.exists()) {
            createDefaultTeamsFile();
        }

        teamsConfig = YamlConfiguration.loadConfiguration(teamsFile);

        ConfigurationSection teamsSection = teamsConfig.getConfigurationSection("teams");
        if (teamsSection != null) {
            for (String teamName : teamsSection.getKeys(false)) {
                String colorName = teamsSection.getString(teamName + ".color", "WHITE");
                ChatColor color = ChatColor.valueOf(colorName);

                Team team = new Team(teamName, color);

                List<String> memberNames = teamsSection.getStringList(teamName + ".members");
                for (String playerName : memberNames) {
                    UUID uuid = Bukkit.getOfflinePlayer(playerName).getUniqueId();
                    team.addMember(uuid);
                }

                teams.put(teamName, team);
                createScoreboardTeam(team);
            }
        }

        plugin.getLogger().info("[TeamManager] Loaded " + teams.size() + " teams");
    }

    private void createDefaultTeamsFile() {
        teamsConfig = new YamlConfiguration();
        teamsConfig.options().header(
            "Archivo de configuración de equipos UHC\n" +
            "Formato:\n" +
            "teams:\n" +
            "  NombreEquipo:\n" +
            "    color: COLOR_NAME\n" +
            "    members:\n" +
            "      - NombreJugador1\n" +
            "      - NombreJugador2"
        );

        teamsConfig.createSection("teams");
        saveTeams();
    }

    public void saveTeams() {
        teamsConfig.set("teams", null);

        for (Team team : teams.values()) {
            String path = "teams." + team.getName();
            teamsConfig.set(path + ".color", team.getColor().name());

            List<String> memberNames = new ArrayList<>();
            for (UUID uuid : team.getMembers()) {
                String name = Bukkit.getOfflinePlayer(uuid).getName();
                if (name != null) {
                    memberNames.add(name);
                }
            }
            teamsConfig.set(path + ".members", memberNames);
        }

        try {
            teamsConfig.save(teamsFile);
            plugin.getLogger().info("[TeamManager] Teams saved successfully");
        } catch (IOException e) {
            plugin.getLogger().severe("[TeamManager] Failed to save teams: " + e.getMessage());
        }
    }

    public boolean createTeam(String teamName, ChatColor color) {
        if (teams.containsKey(teamName)) {
            return false;
        }

        Team team = new Team(teamName, color);
        teams.put(teamName, team);
        createScoreboardTeam(team);
        saveTeams();
        return true;
    }

    public boolean deleteTeam(String teamName) {
        Team team = teams.remove(teamName);
        if (team != null) {
            removeScoreboardTeam(teamName);
            saveTeams();
            return true;
        }
        return false;
    }

    public boolean addPlayerToTeam(String teamName, UUID playerId) {
        Team team = teams.get(teamName);
        if (team == null) {
            return false;
        }

        // Remove player from any existing team
        removePlayerFromAllTeams(playerId);

        team.addMember(playerId);
        updateScoreboardTeam(team);
        saveTeams();
        return true;
    }

    public boolean removePlayerFromTeam(String teamName, UUID playerId) {
        Team team = teams.get(teamName);
        if (team == null) {
            return false;
        }

        team.removeMember(playerId);
        updateScoreboardTeam(team);
        saveTeams();
        return true;
    }

    public void removePlayerFromAllTeams(UUID playerId) {
        for (Team team : teams.values()) {
            team.removeMember(playerId);
        }
        saveTeams();
    }

    public boolean setTeamColor(String teamName, ChatColor color) {
        Team team = teams.get(teamName);
        if (team == null) {
            return false;
        }

        team.setColor(color);
        updateScoreboardTeam(team);
        saveTeams();
        return true;
    }

    public Team getTeam(String teamName) {
        return teams.get(teamName);
    }

    public Team getPlayerTeam(UUID playerId) {
        for (Team team : teams.values()) {
            if (team.isMember(playerId)) {
                return team;
            }
        }
        return null;
    }

    public Collection<Team> getAllTeams() {
        return new ArrayList<>(teams.values());
    }

    public boolean hasTeams() {
        return !teams.isEmpty();
    }

    public int getTeamCount() {
        return teams.size();
    }

    // Scoreboard team management
    private void createScoreboardTeam(Team team) {
        org.bukkit.scoreboard.Team scoreboardTeam = scoreboard.getTeam(team.getName());
        if (scoreboardTeam == null) {
            scoreboardTeam = scoreboard.registerNewTeam(team.getName());
        }

        scoreboardTeam.setColor(team.getColor());
        scoreboardTeam.setPrefix(team.getColorCode());
        scoreboardTeam.setOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY,
                                  org.bukkit.scoreboard.Team.OptionStatus.ALWAYS);

        // Add all online members
        for (UUID memberId : team.getMembers()) {
            Player player = Bukkit.getPlayer(memberId);
            if (player != null) {
                scoreboardTeam.addEntry(player.getName());
            }
        }
    }

    private void updateScoreboardTeam(Team team) {
        org.bukkit.scoreboard.Team scoreboardTeam = scoreboard.getTeam(team.getName());
        if (scoreboardTeam == null) {
            createScoreboardTeam(team);
            return;
        }

        // Update color and formatting
        scoreboardTeam.setColor(team.getColor());
        scoreboardTeam.setPrefix(team.getColorCode());

        // Force update for all online players
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            onlinePlayer.setScoreboard(scoreboard);
        }

        // Clear and re-add members
        scoreboardTeam.getEntries().forEach(scoreboardTeam::removeEntry);
        for (UUID memberId : team.getMembers()) {
            Player player = Bukkit.getPlayer(memberId);
            if (player != null) {
                scoreboardTeam.addEntry(player.getName());
            }
        }
    }

    private void removeScoreboardTeam(String teamName) {
        org.bukkit.scoreboard.Team scoreboardTeam = scoreboard.getTeam(teamName);
        if (scoreboardTeam != null) {
            scoreboardTeam.unregister();
        }
    }

    public void refreshAllScoreboardTeams() {
        plugin.getLogger().info("[TeamManager] Refreshing all scoreboard teams...");

        for (Team team : teams.values()) {
            org.bukkit.scoreboard.Team scoreboardTeam = scoreboard.getTeam(team.getName());
            if (scoreboardTeam == null) {
                scoreboardTeam = scoreboard.registerNewTeam(team.getName());
            }

            // Update team properties
            scoreboardTeam.setColor(team.getColor());
            scoreboardTeam.setPrefix(team.getColorCode());
            scoreboardTeam.setOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY,
                                      org.bukkit.scoreboard.Team.OptionStatus.ALWAYS);
            scoreboardTeam.setOption(org.bukkit.scoreboard.Team.Option.COLLISION_RULE,
                                      org.bukkit.scoreboard.Team.OptionStatus.ALWAYS);

            // Clear and re-add all members
            scoreboardTeam.getEntries().forEach(scoreboardTeam::removeEntry);
            for (UUID memberId : team.getMembers()) {
                Player player = Bukkit.getPlayer(memberId);
                if (player != null && player.isOnline()) {
                    scoreboardTeam.addEntry(player.getName());
                    plugin.getLogger().info("[TeamManager] Added " + player.getName() + " to team " + team.getName() + " with color " + team.getColor());
                }
            }
        }

        // Force all online players to use the main scoreboard to see the updated teams
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setScoreboard(scoreboard);
        }

        plugin.getLogger().info("[TeamManager] All scoreboard teams refreshed");
    }

    public void addPlayerToScoreboardTeam(Player player) {
        Team team = getPlayerTeam(player.getUniqueId());
        if (team != null) {
            org.bukkit.scoreboard.Team scoreboardTeam = scoreboard.getTeam(team.getName());
            if (scoreboardTeam != null) {
                scoreboardTeam.addEntry(player.getName());
            }
        }
    }

    public void removePlayerFromScoreboardTeams(Player player) {
        for (org.bukkit.scoreboard.Team scoreboardTeam : scoreboard.getTeams()) {
            scoreboardTeam.removeEntry(player.getName());
        }
    }

    public void clearAllScoreboardTeamMembers() {
        // Remove all players from all scoreboard teams (but keep the teams)
        for (org.bukkit.scoreboard.Team scoreboardTeam : scoreboard.getTeams()) {
            Set<String> entries = new HashSet<>(scoreboardTeam.getEntries());
            for (String entry : entries) {
                scoreboardTeam.removeEntry(entry);
            }
        }
        plugin.getLogger().info("[TeamManager] Cleared all players from scoreboard teams");
    }
}
