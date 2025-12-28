package UHCPatata.uHCManager.listeners;

import UHCPatata.uHCManager.events.TotemUseEvent;
import UHCPatata.uHCManager.managers.ResurrectionManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Listens for TotemUseEvent and handles resurrection logic
 */
public class TotemUseListener implements Listener {
    private final Plugin plugin;
    private final ResurrectionManager resurrectionManager;

    public TotemUseListener(Plugin plugin, ResurrectionManager resurrectionManager) {
        this.plugin = plugin;
        this.resurrectionManager = resurrectionManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTotemUse(TotemUseEvent event) {
        Player player = event.getPlayer();

        // Attempt resurrection
        boolean success = resurrectionManager.attemptResurrection(player.getUniqueId());

        if (success) {
            // Consume the totem
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item.getType().toString().contains("TOTEM")) {
                item.setAmount(item.getAmount() - 1);
            } else {
                // Try offhand
                item = player.getInventory().getItemInOffHand();
                if (item.getType().toString().contains("TOTEM")) {
                    item.setAmount(item.getAmount() - 1);
                }
            }
        }
    }
}
