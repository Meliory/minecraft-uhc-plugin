package UHCPatata.uHCManager.listeners;

import UHCPatata.uHCManager.managers.TeamManager;
import UHCPatata.uHCManager.team.Team;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.UUID;

public class ChatListener implements Listener {
    private final TeamManager teamManager;

    public ChatListener(TeamManager teamManager) {
        this.teamManager = teamManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerChat(AsyncChatEvent event) {
        Player sender = event.getPlayer();
        Team team = teamManager.getPlayerTeam(sender.getUniqueId());

        // Get message text
        String messageText = PlainTextComponentSerializer.plainText().serialize(event.message());

        // Check if message starts with !
        boolean isGlobal = messageText.startsWith("!");

        if (isGlobal) {
            // Remove ! from message
            messageText = messageText.substring(1).trim();
            Component newMessage = Component.text(messageText);

            if (team == null) {
                // No team, just remove the !
                event.message(newMessage);
                return;
            }

            // Global message with team prefix
            NamedTextColor teamColor = chatColorToNamedTextColor(team.getColor());

            Component teamPrefix = Component.text("[")
                .color(NamedTextColor.GRAY)
                .append(Component.text(team.getName())
                    .color(teamColor))
                .append(Component.text("] ").color(NamedTextColor.GRAY));

            Component playerName = Component.text(sender.getName())
                .color(teamColor);

            Component separator = Component.text(": ").color(NamedTextColor.WHITE);

            Component finalMessage = teamPrefix
                .append(playerName)
                .append(separator)
                .append(newMessage);

            event.renderer((source, sourceDisplayName, msg, viewer) -> finalMessage);
        } else {
            // Team message
            if (team == null) {
                // No team, use default format
                return;
            }

            // Cancel the event and send manually to team members only
            event.setCancelled(true);

            NamedTextColor teamColor = chatColorToNamedTextColor(team.getColor());

            Component teamChatPrefix = Component.text("[TEAM] ")
                .color(NamedTextColor.GREEN);

            Component playerName = Component.text(sender.getName())
                .color(teamColor);

            Component separator = Component.text(": ").color(NamedTextColor.WHITE);

            Component finalMessage = teamChatPrefix
                .append(playerName)
                .append(separator)
                .append(event.message());

            // Send to all team members
            for (UUID memberId : team.getMembers()) {
                Player member = Bukkit.getPlayer(memberId);
                if (member != null && member.isOnline()) {
                    member.sendMessage(finalMessage);
                }
            }
        }
    }

    private NamedTextColor chatColorToNamedTextColor(org.bukkit.ChatColor chatColor) {
        switch (chatColor) {
            case BLACK: return NamedTextColor.BLACK;
            case DARK_BLUE: return NamedTextColor.DARK_BLUE;
            case DARK_GREEN: return NamedTextColor.DARK_GREEN;
            case DARK_AQUA: return NamedTextColor.DARK_AQUA;
            case DARK_RED: return NamedTextColor.DARK_RED;
            case DARK_PURPLE: return NamedTextColor.DARK_PURPLE;
            case GOLD: return NamedTextColor.GOLD;
            case GRAY: return NamedTextColor.GRAY;
            case DARK_GRAY: return NamedTextColor.DARK_GRAY;
            case BLUE: return NamedTextColor.BLUE;
            case GREEN: return NamedTextColor.GREEN;
            case AQUA: return NamedTextColor.AQUA;
            case RED: return NamedTextColor.RED;
            case LIGHT_PURPLE: return NamedTextColor.LIGHT_PURPLE;
            case YELLOW: return NamedTextColor.YELLOW;
            case WHITE: return NamedTextColor.WHITE;
            default: return NamedTextColor.WHITE;
        }
    }
}
