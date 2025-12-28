package UHCPatata.uHCManager.managers;

import UHCPatata.uHCManager.config.UHCConfig;
import UHCPatata.uHCManager.death.DeathMode;
import UHCPatata.uHCManager.team.Team;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.UUID;

/**
 * Manages resurrection logic for the UHC
 * Handles resurrection requests from the Totem plugin
 */
public class ResurrectionManager {
    private final Plugin plugin;
    private final UHCConfig config;
    private final LimboManager limboManager;
    private final TeamManager teamManager;
    private final WinnerDetectionManager winnerDetectionManager;
    private UHCScoreboardManager scoreboardManager;

    public ResurrectionManager(Plugin plugin, UHCConfig config, LimboManager limboManager,
                               TeamManager teamManager, WinnerDetectionManager winnerDetectionManager) {
        this.plugin = plugin;
        this.config = config;
        this.limboManager = limboManager;
        this.teamManager = teamManager;
        this.winnerDetectionManager = winnerDetectionManager;
    }

    /**
     * Sets the scoreboard manager (called after initialization)
     */
    public void setScoreboardManager(UHCScoreboardManager scoreboardManager) {
        this.scoreboardManager = scoreboardManager;
    }

    /**
     * Attempts to resurrect a dead teammate
     *
     * @param reviverUUID UUID of the player using the totem
     * @return true if resurrection was successful, false otherwise
     */
    public boolean attemptResurrection(UUID reviverUUID) {
        Player reviver = Bukkit.getPlayer(reviverUUID);

        if (reviver == null) {
            return false;
        }

        // Check if resurrection is enabled
        if (!isResurrectionEnabled()) {
            return false;
        }

        // Verify reviver is alive
        if (!isPlayerAlive(reviver)) {
            return false;
        }

        // Verify reviver has a team
        Team reviverTeam = teamManager.getPlayerTeam(reviverUUID);
        if (reviverTeam == null) {
            return false;
        }

        // Find a dead teammate in LIMBO
        Player deadTeammate = findDeadTeammate(reviverTeam, reviverUUID);
        if (deadTeammate == null) {
            return false;
        }

        // All conditions met - perform resurrection
        resurrectPlayer(reviver, deadTeammate);

        return true;
    }

    /**
     * Checks if resurrection is enabled in the configuration
     */
    private boolean isResurrectionEnabled() {
        // Check death mode
        String deathModeStr = config.getString("death_mode", "SPECTATOR").toUpperCase();
        DeathMode deathMode;

        try {
            deathMode = DeathMode.valueOf(deathModeStr);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("[ResurrectionManager] Invalid death_mode: " + deathModeStr);
            return false;
        }

        // Resurrection only works in LIMBO mode
        if (deathMode != DeathMode.LIMBO) {
            return false;
        }

        // Check resurrection.enabled
        return config.getBoolean("resurrection.enabled", false);
    }

    /**
     * Checks if a player is alive (survival mode and active in the game)
     */
    private boolean isPlayerAlive(Player player) {
        // Must be in survival or adventure mode
        GameMode mode = player.getGameMode();
        if (mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE) {
            return false;
        }

        // Must not be in LIMBO
        if (limboManager.isInLimbo(player.getUniqueId())) {
            return false;
        }

        return true;
    }

    /**
     * Finds a dead teammate in LIMBO
     * Returns the first available dead teammate found
     */
    private Player findDeadTeammate(Team team, UUID reviverUUID) {
        for (UUID memberId : team.getMembers()) {
            // Skip the reviver
            if (memberId.equals(reviverUUID)) {
                continue;
            }

            // Check if teammate is in LIMBO
            if (!limboManager.isInLimbo(memberId)) {
                continue;
            }

            // Check if teammate is online
            Player teammate = Bukkit.getPlayer(memberId);
            if (teammate == null || !teammate.isOnline()) {
                continue;
            }

            // Found a valid dead teammate
            return teammate;
        }

        return null;
    }

    /**
     * Performs the resurrection
     */
    private void resurrectPlayer(Player reviver, Player deadPlayer) {
        // Get reviver's location
        Location reviverLocation = reviver.getLocation();

        // Remove player from LIMBO and teleport to reviver
        limboManager.removeFromLimbo(deadPlayer, reviverLocation);

        // Add player back to active players (for winner detection)
        winnerDetectionManager.revivePlayer(deadPlayer.getUniqueId());

        // Send messages
        sendResurrectionMessages(reviver, deadPlayer);
    }

    /**
     * Sends resurrection messages to both players and broadcasts to all
     */
    private void sendResurrectionMessages(Player reviver, Player resurrected) {
        // Message to the reviver
        String reviverMessage = config.getString("resurrection.messages.revived_teammate",
                "&aHas revivido a &e{player}&a! Aparecerá junto a ti.");
        reviverMessage = reviverMessage.replace("{player}", resurrected.getName());
        reviver.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(reviverMessage));

        // Broadcast message to all players
        String broadcastMessage = config.getString("resurrection.messages.broadcast",
                "&6&l¡RESURRECCIÓN! &e{revived} &aha sido revivido por &e{reviver}&a!");
        broadcastMessage = broadcastMessage
                .replace("{revived}", resurrected.getName())
                .replace("{reviver}", reviver.getName());

        Component broadcastComponent = LegacyComponentSerializer.legacyAmpersand().deserialize(broadcastMessage);
        Bukkit.broadcast(broadcastComponent);

        // Play lightning sound to all players
        String soundName = config.getString("sounds.resurrection", "minecraft:entity.lightning_bolt.thunder");
        Sound sound;
        try {
            sound = Sound.valueOf(soundName.replace("minecraft:", "").toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("[ResurrectionManager] Invalid sound: " + soundName + ", using ENTITY_LIGHTNING_BOLT_THUNDER");
            sound = Sound.ENTITY_LIGHTNING_BOLT_THUNDER;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        }

        // Spawn particles around resurrected player
        Location playerLocation = resurrected.getLocation();
        World world = playerLocation.getWorld();

        if (world != null) {
            // Totem of Undying particles effect
            world.spawnParticle(Particle.TOTEM_OF_UNDYING,
                    playerLocation.clone().add(0, 1, 0),
                    50,
                    0.5, 0.5, 0.5,
                    0.1);

            // Happy Villager particles
            world.spawnParticle(Particle.HAPPY_VILLAGER,
                    playerLocation.clone().add(0, 1, 0),
                    30,
                    0.5, 0.5, 0.5,
                    0.0);

            // Firework spark particles
            world.spawnParticle(Particle.FIREWORK,
                    playerLocation.clone().add(0, 0.5, 0),
                    20,
                    0.3, 0.3, 0.3,
                    0.1);
        }

        // Register scoreboard for resurrected player
        if (scoreboardManager != null) {
            scoreboardManager.createScoreboard(resurrected);
        }
    }

    /**
     * Gets the number of players currently in LIMBO
     */
    public int getPlayersInLimboCount() {
        return limboManager.getPlayersInLimbo().size();
    }

    /**
     * Checks if a specific player is in LIMBO
     */
    public boolean isPlayerInLimbo(UUID playerId) {
        return limboManager.isInLimbo(playerId);
    }
}
