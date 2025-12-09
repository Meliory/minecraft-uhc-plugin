package UHCPatata.uHCManager.managers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import UHCPatata.uHCManager.utils.TimeFormatter;

public class ActionBarManager {
    private final Plugin plugin;
    private BukkitRunnable actionBarTask;
    private boolean running;

    public ActionBarManager(Plugin plugin) {
        this.plugin = plugin;
        this.running = false;
    }

    public void start(Runnable timeSupplier) {
        if (running) {
            plugin.getLogger().warning("[ActionBar Manager] Already running");
            return;
        }

        running = true;
        actionBarTask = new BukkitRunnable() {
            @Override
            public void run() {
                timeSupplier.run();
            }
        };

        actionBarTask.runTaskTimer(plugin, 0L, 10L);
        plugin.getLogger().info("[ActionBar Manager] Started");
    }

    public void updateActionBar(long remainingMillis) {
        if (!running) {
            return;
        }

        String timeFormatted = TimeFormatter.formatMillis(remainingMillis);

        Component message;
        if (remainingMillis < 60000) {
            message = Component.text("Tiempo: ")
                .color(NamedTextColor.RED)
                .decorate(TextDecoration.BOLD)
                .append(Component.text(timeFormatted).color(NamedTextColor.WHITE));
        } else if (remainingMillis < 300000) {
            message = Component.text("Tiempo: ")
                .color(NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD)
                .append(Component.text(timeFormatted).color(NamedTextColor.WHITE));
        } else {
            message = Component.text("Tiempo: ")
                .color(NamedTextColor.YELLOW)
                .append(Component.text(timeFormatted).color(NamedTextColor.WHITE));
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendActionBar(message);
        }
    }

    public void stop() {
        if (actionBarTask != null) {
            actionBarTask.cancel();
            actionBarTask = null;
        }
        running = false;
        clearActionBars();
        plugin.getLogger().info("[ActionBar Manager] Stopped");
    }

    public void clearActionBars() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendActionBar(Component.empty());
        }
    }

    public boolean isRunning() {
        return running;
    }
}
