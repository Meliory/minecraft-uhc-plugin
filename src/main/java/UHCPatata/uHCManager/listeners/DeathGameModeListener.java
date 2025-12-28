package UHCPatata.uHCManager.listeners;

import UHCPatata.uHCManager.config.UHCConfig;
import UHCPatata.uHCManager.death.DeathMode;
import UHCPatata.uHCManager.game.GamePhase;
import UHCPatata.uHCManager.game.UHCGame;
import UHCPatata.uHCManager.managers.LimboManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;

import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class DeathGameModeListener implements Listener {
    private final Plugin plugin;
    private final UHCGame game;
    private final UHCConfig config;
    private final LimboManager limboManager;
    private final Set<UUID> deadPlayers;
    private final Set<String> bannedPlayers;
    private final Map<UUID, DeathMode> pendingRespawns; // Track players waiting to respawn

    public DeathGameModeListener(Plugin plugin, UHCGame game, UHCConfig config, LimboManager limboManager) {
        this.plugin = plugin;
        this.game = game;
        this.config = config;
        this.limboManager = limboManager;
        this.deadPlayers = new HashSet<>();
        this.bannedPlayers = new HashSet<>();
        this.pendingRespawns = new HashMap<>();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();

        // Only handle deaths during active game phases
        GamePhase currentPhase = game.getCurrentPhase();
        if (currentPhase == GamePhase.WAITING || currentPhase == GamePhase.COUNTDOWN || currentPhase == GamePhase.FINISHED) {
            return;
        }

        // Mark player as dead
        deadPlayers.add(player.getUniqueId());

        // Get death mode from config
        String deathModeStr = config.getString("death_mode", "SPECTATOR").toUpperCase();
        DeathMode deathMode;

        try {
            deathMode = DeathMode.valueOf(deathModeStr);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("[Death Handler] Invalid death_mode: " + deathModeStr + ", using SPECTATOR");
            deathMode = DeathMode.SPECTATOR;
        }

        plugin.getLogger().info("[Death Handler] " + player.getName() + " died. Death mode: " + deathMode);

        // Handle death based on mode
        switch (deathMode) {
            case BAN:
                banPlayer(player);
                break;

            case SPECTATOR:
            case LIMBO:
                // Wait for player to respawn first
                pendingRespawns.put(player.getUniqueId(), deathMode);
                plugin.getLogger().info("[Death Handler] Waiting for " + player.getName() + " to respawn...");
                break;

            default:
                plugin.getLogger().warning("[Death Handler] Unknown death mode: " + deathMode);
                pendingRespawns.put(player.getUniqueId(), DeathMode.SPECTATOR);
                break;
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Check if this player has a pending death mode to apply
        if (!pendingRespawns.containsKey(playerId)) {
            return;
        }

        DeathMode deathMode = pendingRespawns.remove(playerId);
        plugin.getLogger().info("[Death Handler] " + player.getName() + " respawned, applying death mode: " + deathMode);

        // Apply death mode after respawn
        switch (deathMode) {
            case SPECTATOR:
                setToSpectator(player);
                break;

            case LIMBO:
                sendToLimbo(player);
                break;

            default:
                setToSpectator(player);
                break;
        }
    }

    private void banPlayer(Player player) {
        // Create ban message
        String banReason = config.getString("ban_settings.message",
                "Has sido eliminado del UHC. Podrás volver a entrar cuando termine la partida.");

        // Get ban duration from config (in minutes, 0 = permanent until manually unbanned)
        int banDurationMinutes = config.getInt("ban_settings.duration_minutes", 0);

        // Ban the player by name
        BanList banList = Bukkit.getBanList(BanList.Type.NAME);

        Date expiration = null;
        if (banDurationMinutes > 0) {
            expiration = new Date(System.currentTimeMillis() + (banDurationMinutes * 60 * 1000L));
        }

        banList.addBan(player.getName(), banReason, expiration, "UHC System");

        // Track banned player
        bannedPlayers.add(player.getName());

        // Kick the player
        player.kick(Component.text(banReason).color(NamedTextColor.RED));

        plugin.getLogger().info("[Death Handler] " + player.getName() + " has been banned (duration: " +
                (banDurationMinutes == 0 ? "until manually unbanned" : banDurationMinutes + " minutes") + ")");
    }

    private void setToSpectator(Player player) {
        if (player.isOnline()) {
            player.setGameMode(GameMode.SPECTATOR);
            player.sendMessage(Component.text("Has sido eliminado del UHC. Ahora eres espectador.")
                    .color(NamedTextColor.RED));
            plugin.getLogger().info("[Death Handler] " + player.getName() + " set to spectator mode");
        }
    }

    private void sendToLimbo(Player player) {
        if (player.isOnline()) {
            limboManager.sendToLimbo(player);
            plugin.getLogger().info("[Death Handler] " + player.getName() + " sent to LIMBO");
        }
    }

    public void reset() {
        deadPlayers.clear();
        pendingRespawns.clear();

        // Unban all players that were banned by this system
        if (!bannedPlayers.isEmpty()) {
            BanList banList = Bukkit.getBanList(BanList.Type.NAME);

            // Unban all tracked players
            for (String playerName : bannedPlayers) {
                banList.pardon(playerName);
                plugin.getLogger().info("[Death Handler] Unbanned " + playerName);
            }

            bannedPlayers.clear();
        }

        // Clear LIMBO
        limboManager.clearLimbo();

        plugin.getLogger().info("[Death Handler] Reset");
    }

    public boolean isDead(UUID playerId) {
        return deadPlayers.contains(playerId);
    }
}
