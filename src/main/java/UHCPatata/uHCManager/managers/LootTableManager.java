package UHCPatata.uHCManager.managers;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.*;

public class LootTableManager implements Listener {
    private final Plugin plugin;
    private final Map<EntityType, LootModification> modifications;

    public LootTableManager(Plugin plugin) {
        this.plugin = plugin;
        this.modifications = new HashMap<>();
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void addModification(EntityType entityType, List<Material> removeItems, Map<Material, Integer> addItems) {
        modifications.put(entityType, new LootModification(removeItems, addItems));
        plugin.getLogger().info("[LootTable Manager] Added modification for: " + entityType);
    }

    public void clearModifications() {
        modifications.clear();
        plugin.getLogger().info("[LootTable Manager] Cleared all modifications");
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        EntityType type = event.getEntityType();

        if (!modifications.containsKey(type)) {
            return;
        }

        LootModification mod = modifications.get(type);
        List<ItemStack> drops = event.getDrops();

        if (mod.removeItems != null && !mod.removeItems.isEmpty()) {
            drops.removeIf(item -> mod.removeItems.contains(item.getType()));
        }

        if (mod.addItems != null && !mod.addItems.isEmpty()) {
            for (Map.Entry<Material, Integer> entry : mod.addItems.entrySet()) {
                drops.add(new ItemStack(entry.getKey(), entry.getValue()));
            }
        }

        plugin.getLogger().info("[LootTable Manager] Modified loot for: " + type);
    }

    private static class LootModification {
        final List<Material> removeItems;
        final Map<Material, Integer> addItems;

        LootModification(List<Material> removeItems, Map<Material, Integer> addItems) {
            this.removeItems = removeItems != null ? removeItems : new ArrayList<>();
            this.addItems = addItems != null ? addItems : new HashMap<>();
        }
    }
}
