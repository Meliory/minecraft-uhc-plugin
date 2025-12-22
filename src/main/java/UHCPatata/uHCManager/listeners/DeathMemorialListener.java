package UHCPatata.uHCManager.listeners;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Skull;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.Plugin;

public class DeathMemorialListener implements Listener {
    private final Plugin plugin;

    public DeathMemorialListener(Plugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        Location deathLocation = player.getLocation();

        // Get the block at the death location
        Block deathBlock = deathLocation.getBlock();

        // Place nether brick fence at death location
        deathBlock.setType(Material.NETHER_BRICK_FENCE);

        // Place player skull on top of the fence
        Block skullBlock = deathBlock.getRelative(BlockFace.UP);
        skullBlock.setType(Material.PLAYER_HEAD);

        // Set the skull to be the player's head
        if (skullBlock.getState() instanceof Skull skull) {
            skull.setOwningPlayer(player);
            skull.update();

            plugin.getLogger().info("[Death Memorial] Created memorial for " + player.getName() +
                                  " at " + String.format("%.2f, %.2f, %.2f",
                                  deathLocation.getX(),
                                  deathLocation.getY(),
                                  deathLocation.getZ()));
        } else {
            plugin.getLogger().warning("[Death Memorial] Failed to set skull owner for " + player.getName());
        }
    }
}
