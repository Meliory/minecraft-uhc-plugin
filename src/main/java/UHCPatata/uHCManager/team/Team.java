package UHCPatata.uHCManager.team;

import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Team {
    private final String name;
    private ChatColor color;
    private final List<UUID> members;

    public Team(String name, ChatColor color) {
        this.name = name;
        this.color = color;
        this.members = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public ChatColor getColor() {
        return color;
    }

    public void setColor(ChatColor color) {
        this.color = color;
    }

    public List<UUID> getMembers() {
        return new ArrayList<>(members);
    }

    public void addMember(UUID playerId) {
        if (!members.contains(playerId)) {
            members.add(playerId);
        }
    }

    public void removeMember(UUID playerId) {
        members.remove(playerId);
    }

    public boolean isMember(UUID playerId) {
        return members.contains(playerId);
    }

    public int getMemberCount() {
        return members.size();
    }

    public String getColoredName() {
        return color + name;
    }

    public String getColorCode() {
        return color.toString();
    }
}
