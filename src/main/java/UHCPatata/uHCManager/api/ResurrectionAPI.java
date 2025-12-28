package UHCPatata.uHCManager.api;

import UHCPatata.uHCManager.managers.ResurrectionManager;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Public API for resurrection functionality
 * This API can be used by external plugins (like TotemRevival) to request resurrections
 */
public class ResurrectionAPI {
    private static ResurrectionManager resurrectionManager;

    /**
     * Initializes the API with the resurrection manager
     * Should only be called by UHCManager
     *
     * @param manager the resurrection manager instance
     */
    public static void initialize(ResurrectionManager manager) {
        resurrectionManager = manager;
    }

    /**
     * Attempts to resurrect a dead teammate
     *
     * @param reviverUUID UUID of the player attempting the resurrection
     * @return true if resurrection was successful, false otherwise
     */
    public static boolean attemptResurrection(UUID reviverUUID) {
        if (resurrectionManager == null) {
            return false;
        }

        return resurrectionManager.attemptResurrection(reviverUUID);
    }

    /**
     * Attempts to resurrect a dead teammate
     *
     * @param reviver the player attempting the resurrection
     * @return true if resurrection was successful, false otherwise
     */
    public static boolean attemptResurrection(Player reviver) {
        return attemptResurrection(reviver.getUniqueId());
    }

    /**
     * Checks if a player is currently in LIMBO
     *
     * @param playerId the UUID of the player to check
     * @return true if the player is in LIMBO, false otherwise
     */
    public static boolean isPlayerInLimbo(UUID playerId) {
        if (resurrectionManager == null) {
            return false;
        }

        return resurrectionManager.isPlayerInLimbo(playerId);
    }

    /**
     * Gets the number of players currently in LIMBO
     *
     * @return the number of players in LIMBO
     */
    public static int getPlayersInLimboCount() {
        if (resurrectionManager == null) {
            return 0;
        }

        return resurrectionManager.getPlayersInLimboCount();
    }

    /**
     * Checks if the API is initialized
     *
     * @return true if the API is ready to use, false otherwise
     */
    public static boolean isInitialized() {
        return resurrectionManager != null;
    }
}
