package UHCPatata.uHCManager.managers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.time.Duration;

public class AnnouncementManager {
    private final Plugin plugin;
    private final LegacyComponentSerializer serializer;

    public AnnouncementManager(Plugin plugin) {
        this.plugin = plugin;
        this.serializer = LegacyComponentSerializer.legacyAmpersand();
    }

    public void broadcast(String message) {
        Component component = serializer.deserialize(message);
        Bukkit.getServer().sendMessage(component);
        plugin.getLogger().info("[Announcement] " + message);
    }

    public void broadcastTitle(String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        Component titleComponent = serializer.deserialize(title);
        Component subtitleComponent = subtitle != null ? serializer.deserialize(subtitle) : Component.empty();

        Title titleObj = Title.title(
            titleComponent,
            subtitleComponent,
            Title.Times.times(
                Duration.ofMillis(fadeIn * 50L),
                Duration.ofMillis(stay * 50L),
                Duration.ofMillis(fadeOut * 50L)
            )
        );

        Bukkit.getServer().showTitle(titleObj);
        plugin.getLogger().info("[Announcement] Title: " + title);
    }

    public void announceCountdown(int seconds) {
        String message = "&e&lUHC comienza en &c&l" + seconds + " &e&lsegundos!";

        Component titleComponent = Component.text(String.valueOf(seconds))
            .color(seconds <= 3 ? NamedTextColor.RED : NamedTextColor.YELLOW)
            .decorate(TextDecoration.BOLD);

        Component subtitleComponent = Component.text("Preparate!")
            .color(NamedTextColor.GOLD);

        Title title = Title.title(
            titleComponent,
            subtitleComponent,
            Title.Times.times(Duration.ofMillis(0), Duration.ofMillis(1000), Duration.ofMillis(250))
        );

        Bukkit.getServer().showTitle(title);
        Bukkit.getServer().sendMessage(serializer.deserialize(message));
    }

    public void announceStart() {
        broadcastTitle("&a&lCOMIENZA!", "&eQue comience la batalla!", 5, 40, 10);
        broadcast("&a&l>> &eUHC ha comenzado! Buena suerte!");
    }

    public void announcePvPEnabled() {
        broadcastTitle("&c&lPVP ACTIVADO", "&eCuidado con los demas jugadores!", 10, 40, 10);
        broadcast("&c&l>> &ePVP ha sido activado!");
    }

    public void announceBorderClosing() {
        broadcastTitle("&6&lBORDE CERRANDO", "&eEl mundo se esta reduciendo!", 10, 40, 10);
        broadcast("&6&l>> &eEl borde del mundo esta cerrando!");
    }

    public void announceDeathmatch() {
        broadcastTitle("&4&lDEATHMATCH", "&cEl borde se cierra a 0!", 10, 60, 10);
        broadcast("&4&l>> &cDEATHMATCH! Ultima batalla!");
    }

    public void announceTimeRemaining(String timeFormatted) {
        broadcast("&e&l>> &eTiempo restante: &f" + timeFormatted);
    }
}
