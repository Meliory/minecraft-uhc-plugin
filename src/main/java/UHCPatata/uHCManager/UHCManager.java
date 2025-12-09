package UHCPatata.uHCManager;

import UHCPatata.uHCManager.commands.UHCCommand;
import UHCPatata.uHCManager.config.UHCConfig;
import UHCPatata.uHCManager.game.UHCGame;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class UHCManager extends JavaPlugin {

    private UHCConfig config;
    private UHCGame game;

    @Override
    public void onEnable() {
        getLogger().info("[UHC Manager] Starting plugin initialization");

        config = new UHCConfig(this);
        game = new UHCGame(this, config);

        UHCCommand commandExecutor = new UHCCommand(game);
        PluginCommand uhcCommand = getCommand("uhc");
        if (uhcCommand != null) {
            uhcCommand.setExecutor(commandExecutor);
            uhcCommand.setTabCompleter(commandExecutor);
        } else {
            getLogger().severe("[UHC Manager] Failed to register /uhc command!");
        }

        getLogger().info("[UHC Manager] Plugin enabled successfully");
    }

    @Override
    public void onDisable() {
        if (game != null) {
            game.stop();
        }

        getLogger().info("[UHC Manager] Plugin disabled");
    }

    public UHCGame getGame() {
        return game;
    }

    public UHCConfig getUHCConfig() {
        return config;
    }
}
