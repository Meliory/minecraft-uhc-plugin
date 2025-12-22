package UHCPatata.uHCManager.managers;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.plugin.Plugin;

public class WorldBorderManager {
    private final Plugin plugin;
    private final boolean netherSync;
    private final boolean endSync;

    public WorldBorderManager(Plugin plugin, boolean netherSync, boolean endSync) {
        this.plugin = plugin;
        this.netherSync = netherSync;
        this.endSync = endSync;
    }

    public void setInitialSize(double radius) {
        for (World world : plugin.getServer().getWorlds()) {
            if (!shouldApplyBorder(world)) {
                plugin.getLogger().info("[WorldBorder Manager] Skipping " + world.getName() + " (sync disabled)");
                continue;
            }

            WorldBorder border = world.getWorldBorder();
            border.setCenter(new Location(world, 0, 64, 0));
            double diameter = radius * 2.0;
            border.setSize(diameter);

            plugin.getLogger().info("[WorldBorder Manager] Set initial border for " +
                                  world.getName() + ": center=(0,0) radius=" + radius +
                                  " diameter=" + diameter);
        }
    }

    public void startClosing(double finalRadius, long durationSeconds) {
        for (World world : plugin.getServer().getWorlds()) {
            if (!shouldApplyBorder(world)) {
                continue;
            }

            WorldBorder border = world.getWorldBorder();
            double finalDiameter = finalRadius * 2.0;
            // Convert seconds to ticks (1 second = 20 ticks)
            long durationTicks = durationSeconds * 20L;
            border.changeSize(finalDiameter, durationTicks);

            plugin.getLogger().info("[WorldBorder Manager] Border closing in " +
                                  world.getName() + " to radius=" + finalRadius +
                                  " diameter=" + finalDiameter +
                                  " over " + durationSeconds + " seconds");
        }
    }

    public void setSize(double radius) {
        for (World world : plugin.getServer().getWorlds()) {
            if (!shouldApplyBorder(world)) {
                continue;
            }

            WorldBorder border = world.getWorldBorder();
            double diameter = radius * 2.0;
            border.setSize(diameter);

            plugin.getLogger().info("[WorldBorder Manager] Set border for " +
                                  world.getName() + ": radius=" + radius +
                                  " diameter=" + diameter);
        }
    }

    public void reset() {
        for (World world : plugin.getServer().getWorlds()) {
            WorldBorder border = world.getWorldBorder();
            border.reset();
            plugin.getLogger().info("[WorldBorder Manager] Reset border in " + world.getName());
        }
    }

    private boolean shouldApplyBorder(World world) {
        World.Environment env = world.getEnvironment();

        if (env == World.Environment.NORMAL) {
            return true;
        }

        if (env == World.Environment.NETHER) {
            return netherSync;
        }

        if (env == World.Environment.THE_END) {
            return endSync;
        }

        return false;
    }

    public double getCurrentRadius(World world) {
        return world.getWorldBorder().getSize() / 2.0;
    }

    public double getCurrentDiameter(World world) {
        return world.getWorldBorder().getSize();
    }
}
