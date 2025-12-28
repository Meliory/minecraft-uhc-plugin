package UHCPatata.uHCManager.listeners;

import UHCPatata.uHCManager.game.UHCGame;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * Listens for PvP damage events and prevents damage when PvP is disabled
 */
public class PvPListener implements Listener {
    private final UHCGame game;

    public PvPListener(UHCGame game) {
        this.game = game;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        // Check if PvP is already enabled
        if (game.isPvPEnabled()) {
            return;
        }

        // Check if the damaged entity is a player
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player victim = (Player) event.getEntity();
        Player attacker = null;

        // Check if the damager is a player (direct attack)
        if (event.getDamager() instanceof Player) {
            attacker = (Player) event.getDamager();
        }
        // Check if the damager is a projectile shot by a player
        else if (event.getDamager() instanceof Projectile) {
            Projectile projectile = (Projectile) event.getDamager();
            if (projectile.getShooter() instanceof Player) {
                attacker = (Player) projectile.getShooter();
            }
        }

        // If there's a player attacker, cancel the event (PvP is disabled)
        if (attacker != null) {
            event.setCancelled(true);
            // Don't send message - just cancel silently
        }
    }
}
