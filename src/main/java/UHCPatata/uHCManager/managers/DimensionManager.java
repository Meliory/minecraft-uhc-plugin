package UHCPatata.uHCManager.managers;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;

public class DimensionManager implements Listener {
    private final Plugin plugin;
    private boolean netherClosed = false;
    private boolean endBlocked = false;

    public DimensionManager(Plugin plugin, boolean endBlocked) {
        this.plugin = plugin;
        this.endBlocked = endBlocked;
    }

    public void setEndBlocked(boolean blocked) {
        this.endBlocked = blocked;
        plugin.getLogger().info("[Dimension Manager] End " + (blocked ? "blocked" : "unblocked"));
    }

    public void closeNether() {
        if (netherClosed) {
            plugin.getLogger().warning("[Dimension Manager] Nether is already closed");
            return;
        }

        netherClosed = true;

        // Teleport all players in the Nether to the Overworld
        World overworld = null;
        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() == World.Environment.NORMAL) {
                overworld = world;
                break;
            }
        }

        if (overworld == null) {
            plugin.getLogger().severe("[Dimension Manager] No overworld found!");
            return;
        }

        int teleportedCount = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getWorld().getEnvironment() == World.Environment.NETHER) {
                Location netherLoc = player.getLocation();

                // Convert Nether coordinates to Overworld coordinates (multiply by 8)
                double overworldX = netherLoc.getX() * 8;
                double overworldZ = netherLoc.getZ() * 8;

                // Find highest safe block at those coordinates
                int safeY = overworld.getHighestBlockYAt((int) overworldX, (int) overworldZ) + 1;

                Location safeLoc = new Location(overworld, overworldX, safeY, overworldZ,
                                               netherLoc.getYaw(), netherLoc.getPitch());

                player.teleport(safeLoc);
                player.sendMessage("§c§lEl Nether ha sido cerrado! Has sido teletransportado al Overworld.");

                teleportedCount++;
                plugin.getLogger().info("[Dimension Manager] Teleported " + player.getName() +
                                      " from Nether to Overworld at " +
                                      String.format("%.2f, %d, %.2f", overworldX, safeY, overworldZ));
            }
        }

        plugin.getLogger().info("[Dimension Manager] Nether closed. Teleported " + teleportedCount + " players");
    }

    @EventHandler
    public void onPlayerPortal(PlayerPortalEvent event) {
        World.Environment destination = null;

        // Detect portal destination
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) {
            // Player is trying to use a nether portal
            if (event.getFrom().getWorld().getEnvironment() == World.Environment.NORMAL) {
                destination = World.Environment.NETHER;
            }
        } else if (event.getCause() == PlayerTeleportEvent.TeleportCause.END_PORTAL) {
            destination = World.Environment.THE_END;
        }

        // Block Nether access if closed
        if (destination == World.Environment.NETHER && netherClosed) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§c§lEl Nether está cerrado y no se puede acceder!");
            plugin.getLogger().info("[Dimension Manager] Blocked " + event.getPlayer().getName() +
                                  " from entering Nether (closed)");
        }

        // Block End access if blocked
        if (destination == World.Environment.THE_END && endBlocked) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§c§lEl End está bloqueado!");
            plugin.getLogger().info("[Dimension Manager] Blocked " + event.getPlayer().getName() +
                                  " from entering End (blocked)");
        }
    }

    public boolean isNetherClosed() {
        return netherClosed;
    }

    public boolean isEndBlocked() {
        return endBlocked;
    }
}
