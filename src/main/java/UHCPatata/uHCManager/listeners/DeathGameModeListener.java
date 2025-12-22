package UHCPatata.uHCManager.listeners;

import UHCPatata.uHCManager.config.UHCConfig;
import UHCPatata.uHCManager.game.GamePhase;
import UHCPatata.uHCManager.game.UHCGame;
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
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Date;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class DeathGameModeListener implements Listener {
    private final Plugin plugin;
    private final UHCGame game;
    private final UHCConfig config;
    private final Set<UUID> deadPlayers;
    private final Set<String> bannedPlayers;

    public DeathGameModeListener(Plugin plugin, UHCGame game, UHCConfig config) {
        this.plugin = plugin;
        this.game = game;
        this.config = config;
        this.deadPlayers = new HashSet<>();
        this.bannedPlayers = new HashSet<>();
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

        // Check if ban on death is enabled
        boolean banOnDeath = config.getBoolean("ban_on_death", false);

        if (banOnDeath) {
            // Ban the player
            banPlayer(player);
        } else {
            // Set to spectator mode after respawn
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (player.isOnline()) {
                        player.setGameMode(GameMode.SPECTATOR);
                        player.sendMessage(Component.text("Has sido eliminado del UHC. Ahora eres espectador.")
                                .color(NamedTextColor.RED));
                        plugin.getLogger().info("[Death Handler] " + player.getName() + " set to spectator mode");
                    }
                }
            }.runTaskLater(plugin, 1L); // Run 1 tick later to ensure respawn
        }
    }

    private void banPlayer(Player player) {
        // Create ban message
        String banReason = config.getString("ban_on_death_message",
                "Has sido eliminado del UHC. Podrás volver a entrar cuando termine la partida.");

        // Get ban duration from config (in minutes, 0 = permanent until manually unbanned)
        int banDurationMinutes = config.getInt("ban_duration_minutes", 0);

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

    public void reset() {
        deadPlayers.clear();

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

        plugin.getLogger().info("[Death Handler] Reset");
    }

    public boolean isDead(UUID playerId) {
        return deadPlayers.contains(playerId);
    }
}
