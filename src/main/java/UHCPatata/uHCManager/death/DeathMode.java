package UHCPatata.uHCManager.death;

/**
 * Defines the behavior when a player dies in UHC
 */
public enum DeathMode {
    /**
     * Player is banned from the server until the game ends
     */
    BAN,

    /**
     * Player is set to spectator mode and cannot revive
     */
    SPECTATOR,

    /**
     * Player is sent to the LIMBO dimension and can be revived by teammates
     */
    LIMBO
}
