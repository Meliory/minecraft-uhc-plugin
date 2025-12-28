package UHCPatata.uHCManager.managers;

import UHCPatata.uHCManager.config.UHCConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Manages the LIMBO dimension where dead players wait for resurrection
 * LIMBO is a separate void world created specifically for this purpose
 */
public class LimboManager implements Listener {
    private final Plugin plugin;
    private final UHCConfig config;
    private final Set<UUID> playersInLimbo;
    private World limboWorld;

    // Default LIMBO world name
    private static final String LIMBO_WORLD_NAME = "uhc_limbo";

    // Spawn coordinates in LIMBO world
    private static final int SPAWN_X = 0;
    private static final int SPAWN_Y = 100;
    private static final int SPAWN_Z = 0;

    public LimboManager(Plugin plugin, UHCConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.playersInLimbo = new HashSet<>();

        // Create LIMBO world on initialization
        createLimboWorld();
    }

    /**
     * Creates the LIMBO world if it doesn't exist
     */
    private void createLimboWorld() {
        // Check if world already exists
        limboWorld = Bukkit.getWorld(LIMBO_WORLD_NAME);

        if (limboWorld != null) {
            plugin.getLogger().info("[LimboManager] LIMBO world already exists: " + LIMBO_WORLD_NAME);
            return;
        }

        plugin.getLogger().info("[LimboManager] Creating LIMBO world...");

        // Create world creator for VOID world
        WorldCreator creator = new WorldCreator(LIMBO_WORLD_NAME);
        creator.environment(World.Environment.NORMAL);
        creator.type(WorldType.FLAT);
        creator.generateStructures(false);

        // Use void generator settings
        creator.generator(new VoidChunkGenerator());

        // Create the world
        limboWorld = Bukkit.createWorld(creator);

        if (limboWorld == null) {
            plugin.getLogger().severe("[LimboManager] Failed to create LIMBO world!");
            return;
        }

        // Configure world settings
        limboWorld.setDifficulty(Difficulty.PEACEFUL);
        limboWorld.setSpawnFlags(false, false); // No monsters, no animals
        limboWorld.setPVP(false);
        limboWorld.setTime(18000); // Night time

        plugin.getLogger().info("[LimboManager] LIMBO world created successfully!");
    }

    /**
     * Sends a player to LIMBO
     */
    public void sendToLimbo(Player player) {
        if (playersInLimbo.contains(player.getUniqueId())) {
            plugin.getLogger().warning("[LimboManager] Player " + player.getName() + " is already in LIMBO");
            return;
        }

        if (limboWorld == null) {
            plugin.getLogger().severe("[LimboManager] LIMBO world not initialized! Cannot send player.");
            return;
        }

        // Create LIMBO location
        Location limboLocation = new Location(limboWorld, SPAWN_X + 0.5, SPAWN_Y, SPAWN_Z + 0.5, 0, 0);

        // Build LIMBO cage
        buildLimboCage(limboLocation);

        // Ensure LIMBO chunk is loaded before teleporting
        if (!limboWorld.isChunkLoaded(SPAWN_X >> 4, SPAWN_Z >> 4)) {
            limboWorld.loadChunk(SPAWN_X >> 4, SPAWN_Z >> 4);
        }

        // Teleport player to LIMBO asynchronously to handle cross-world teleports correctly
        player.teleportAsync(limboLocation).thenAccept(success -> {
            if (success) {
                // Set to adventure mode (cannot break blocks or interact)
                player.setGameMode(GameMode.ADVENTURE);

                // Clear inventory
                player.getInventory().clear();

                // Add to LIMBO set
                playersInLimbo.add(player.getUniqueId());

                // Send message
                String message = config.getString("resurrection.messages.sent_to_limbo",
                        "&cHas muerto! Espera a que un compañero de equipo te reviva con el Totem de Resurrección.");
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(message));

                plugin.getLogger().info("[LimboManager] " + player.getName() + " sent to LIMBO world");
            } else {
                plugin.getLogger().severe("[LimboManager] Failed to teleport " + player.getName() + " to LIMBO!");
            }
        });
    }

    /**
     * Removes a player from LIMBO and teleports them to the specified location
     */
    public void removeFromLimbo(Player player, Location destination) {
        if (!playersInLimbo.contains(player.getUniqueId())) {
            plugin.getLogger().warning("[LimboManager] Player " + player.getName() + " is not in LIMBO");
            return;
        }

        // Remove from LIMBO set
        playersInLimbo.remove(player.getUniqueId());

        // Ensure destination chunk is loaded before teleporting
        if (!destination.getWorld().isChunkLoaded(destination.getBlockX() >> 4, destination.getBlockZ() >> 4)) {
            destination.getWorld().loadChunk(destination.getBlockX() >> 4, destination.getBlockZ() >> 4);
        }

        // Teleport to destination asynchronously to handle cross-world teleports better
        player.teleportAsync(destination).thenAccept(success -> {
            if (success) {
                // Set to survival mode
                player.setGameMode(GameMode.SURVIVAL);

                // Clear inventory (resurrected players have no items)
                player.getInventory().clear();

                // Full health
                player.setHealth(player.getMaxHealth());
                player.setFoodLevel(20);
                player.setSaturation(20);

                // Send message
                String message = config.getString("resurrection.messages.revived",
                        "&a¡Has sido revivido! Vuelves al juego sin items.");
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(message));
            } else {
                // Re-add to LIMBO if teleport failed
                playersInLimbo.add(player.getUniqueId());
            }
        });
    }

    /**
     * Checks if a player is in LIMBO
     */
    public boolean isInLimbo(UUID playerId) {
        return playersInLimbo.contains(playerId);
    }

    /**
     * Gets all players currently in LIMBO
     */
    public Set<UUID> getPlayersInLimbo() {
        return new HashSet<>(playersInLimbo);
    }

    /**
     * Clears all players from LIMBO (used on reset)
     */
    public void clearLimbo() {
        // Teleport all LIMBO players back to overworld spawn
        World overworld = Bukkit.getWorld("world");
        if (overworld != null) {
            Location spawn = overworld.getSpawnLocation();

            for (UUID playerId : new HashSet<>(playersInLimbo)) {
                Player player = Bukkit.getPlayer(playerId);
                if (player != null && player.isOnline()) {
                    player.teleport(spawn);
                    player.setGameMode(GameMode.SURVIVAL);
                }
            }
        }

        playersInLimbo.clear();
        plugin.getLogger().info("[LimboManager] LIMBO cleared");
    }

    /**
     * Builds the LIMBO cage around the player
     */
    private void buildLimboCage(Location center) {
        int radius = config.getInt("limbo.cube_radius", 3);
        String blockType = config.getString("limbo.block", "minecraft:black_concrete");

        Material material;
        try {
            material = Material.valueOf(blockType.replace("minecraft:", "").toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("[LimboManager] Invalid block type: " + blockType + ", using BLACK_CONCRETE");
            material = Material.BLACK_CONCRETE;
        }

        World world = center.getWorld();
        int centerX = center.getBlockX();
        int centerY = center.getBlockY();
        int centerZ = center.getBlockZ();

        // Build a hollow cube
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    // Only place blocks on the outer shell (hollow cube)
                    if (Math.abs(x) == radius || Math.abs(y) == radius || Math.abs(z) == radius) {
                        Block block = world.getBlockAt(centerX + x, centerY + y, centerZ + z);
                        block.setType(material);
                    }
                }
            }
        }

        // Place a solid floor at the player's feet to prevent flying kick
        Block floorBlock = world.getBlockAt(centerX, centerY - 1, centerZ);
        floorBlock.setType(material);

        plugin.getLogger().info("[LimboManager] Built LIMBO cage at " + centerX + ", " + centerY + ", " + centerZ);
    }

    /**
     * Gets the LIMBO world
     */
    public World getLimboWorld() {
        return limboWorld;
    }

    // ========== EVENT LISTENERS ==========

    /**
     * Prevents players in LIMBO from moving
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();

        if (!playersInLimbo.contains(player.getUniqueId())) {
            return;
        }

        // Check if player actually moved (not just looking around)
        Location from = event.getFrom();
        Location to = event.getTo();

        if (to == null) {
            return;
        }

        // Allow rotation but not position change
        if (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()) {
            event.setCancelled(true);
        }
    }

    /**
     * Prevents players in LIMBO from using commands (except OPs)
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();

        if (!playersInLimbo.contains(player.getUniqueId())) {
            return;
        }

        // Allow OPs to use commands in LIMBO
        if (player.isOp()) {
            return;
        }

        // Block all commands for non-OP players in LIMBO
        event.setCancelled(true);
        player.sendMessage(Component.text("No puedes usar comandos mientras estás en el LIMBO.")
                .color(NamedTextColor.RED));
    }

    /**
     * Void chunk generator for LIMBO world
     * Generates completely empty chunks (no blocks at all)
     */
    private static class VoidChunkGenerator extends org.bukkit.generator.ChunkGenerator {
        // Don't override anything - this creates a void world by default
        // All chunks will be completely empty (air)

        @Override
        public Location getFixedSpawnLocation(World world, java.util.Random random) {
            return new Location(world, SPAWN_X + 0.5, SPAWN_Y, SPAWN_Z + 0.5);
        }
    }
}
