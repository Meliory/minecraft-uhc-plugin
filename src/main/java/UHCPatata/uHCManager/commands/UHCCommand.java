package UHCPatata.uHCManager.commands;

import UHCPatata.uHCManager.game.UHCGame;
import UHCPatata.uHCManager.utils.TimeFormatter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameRule;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class UHCCommand implements CommandExecutor, TabCompleter {
    private final UHCGame game;

    public UHCCommand(UHCGame game) {
        this.game = game;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "start":
                return handleStart(sender);

            case "stop":
                return handleStop(sender);

            case "pause":
                return handlePause(sender);

            case "resume":
                return handleResume(sender);

            case "reset":
                return handleReset(sender);

            case "time":
                return handleTime(sender, args);

            case "config":
                return handleConfig(sender, args);

            case "reload":
                return handleReload(sender);

            case "status":
                return handleStatus(sender);

            default:
                sender.sendMessage(Component.text("Comando desconocido. Usa /uhc help").color(NamedTextColor.RED));
                return true;
        }
    }

    private boolean handleStart(CommandSender sender) {
        try {
            game.start();
            sender.sendMessage(Component.text("UHC iniciado correctamente!").color(NamedTextColor.GREEN));
            return true;
        } catch (Exception e) {
            sender.sendMessage(Component.text("Error al iniciar: " + e.getMessage()).color(NamedTextColor.RED));
            return false;
        }
    }

    private boolean handleStop(CommandSender sender) {
        game.stop();
        sender.sendMessage(Component.text("UHC detenido").color(NamedTextColor.YELLOW));
        return true;
    }

    private boolean handlePause(CommandSender sender) {
        game.pause();
        sender.sendMessage(Component.text("UHC pausado").color(NamedTextColor.YELLOW));
        return true;
    }

    private boolean handleResume(CommandSender sender) {
        game.resume();
        sender.sendMessage(Component.text("UHC reanudado").color(NamedTextColor.GREEN));
        return true;
    }

    private boolean handleReset(CommandSender sender) {
        game.reset();
        sender.sendMessage(Component.text("UHC reseteado completamente").color(NamedTextColor.GREEN));
        return true;
    }

    private boolean handleTime(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Uso: /uhc time <set|add|remove> <tiempo>").color(NamedTextColor.RED));
            sender.sendMessage(Component.text("Ejemplos: /uhc time set 300  o  /uhc time add 1h  o  /uhc time remove 30s").color(NamedTextColor.GRAY));
            return false;
        }

        String action = args[1].toLowerCase();

        if (args.length < 3) {
            sender.sendMessage(Component.text("Debes especificar el tiempo").color(NamedTextColor.RED));
            sender.sendMessage(Component.text("Formatos validos: segundos (300), minutos (30m), horas (1h)").color(NamedTextColor.GRAY));
            return false;
        }

        if (game.getTimer().getState() == UHCPatata.uHCManager.timer.TimerState.IDLE) {
            sender.sendMessage(Component.text("El timer debe estar iniciado para ajustar el tiempo").color(NamedTextColor.RED));
            sender.sendMessage(Component.text("Usa /uhc start primero").color(NamedTextColor.YELLOW));
            return false;
        }

        long seconds = TimeFormatter.parseTimeString(args[2]);
        if (seconds < 0) {
            sender.sendMessage(Component.text("Formato de tiempo invalido: " + args[2]).color(NamedTextColor.RED));
            sender.sendMessage(Component.text("Formatos validos: segundos (300), minutos (30m), horas (1h)").color(NamedTextColor.GRAY));
            return false;
        }

        long currentElapsed = game.getTimer().getElapsedMillis() / 1000;

        switch (action) {
            case "set":
                game.getTimer().setTime(seconds * 1000);
                sender.sendMessage(Component.text("Tiempo establecido a: " + TimeFormatter.formatSeconds(seconds)).color(NamedTextColor.GREEN));
                sender.sendMessage(Component.text("Tiempo transcurrido actual: " + TimeFormatter.formatSeconds(game.getTimer().getElapsedMillis() / 1000)).color(NamedTextColor.GRAY));
                return true;

            case "add":
                long newTimeAdd = currentElapsed + seconds;
                game.getTimer().setTime(newTimeAdd * 1000);
                sender.sendMessage(Component.text("Añadidos " + seconds + " segundos").color(NamedTextColor.GREEN));
                sender.sendMessage(Component.text("Tiempo transcurrido actual: " + TimeFormatter.formatSeconds(newTimeAdd)).color(NamedTextColor.GRAY));
                return true;

            case "remove":
                long newTimeRemove = Math.max(0, currentElapsed - seconds);
                game.getTimer().setTime(newTimeRemove * 1000);
                sender.sendMessage(Component.text("Eliminados " + seconds + " segundos").color(NamedTextColor.GREEN));
                sender.sendMessage(Component.text("Tiempo transcurrido actual: " + TimeFormatter.formatSeconds(newTimeRemove)).color(NamedTextColor.GRAY));
                return true;

            default:
                sender.sendMessage(Component.text("Accion invalida. Usa: set, add o remove").color(NamedTextColor.RED));
                return false;
        }
    }

    private boolean handleConfig(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Uso: /uhc config <categoria> ...").color(NamedTextColor.RED));
            sender.sendMessage(Component.text("Categorias: gamerule, time, border, messages, sounds").color(NamedTextColor.GRAY));
            return false;
        }

        String category = args[1].toLowerCase();

        switch (category) {
            case "gamerule":
                return handleGameRule(sender, args);

            case "time":
            case "border":
            case "messages":
            case "sounds":
            case "teleport":
                return handleConfigCategory(sender, category, args);

            default:
                sender.sendMessage(Component.text("Categoria desconocida: " + category).color(NamedTextColor.RED));
                return false;
        }
    }

    private boolean handleGameRule(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(Component.text("Uso: /uhc config gamerule <regla> <valor>").color(NamedTextColor.RED));
            return false;
        }

        String ruleName = args[2];
        String value = args[3];

        GameRule<?> gameRule = GameRule.getByName(ruleName);
        if (gameRule == null) {
            sender.sendMessage(Component.text("Game rule no valida: " + ruleName).color(NamedTextColor.RED));
            return false;
        }

        game.getConfig().set("game_rules." + ruleName, value);
        game.getGameRuleManager().setGameRule(ruleName, value);

        sender.sendMessage(Component.text("Game rule actualizada: " + ruleName + " = " + value).color(NamedTextColor.GREEN));
        return true;
    }

    private boolean handleConfigCategory(CommandSender sender, String category, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(Component.text("Uso: /uhc config " + category + " <clave> <valor>").color(NamedTextColor.RED));
            return false;
        }

        String key = args[2];
        String value = args[3];

        String path;
        if (category.equals("teleport")) {
            path = "teleport_settings." + key;
        } else if (category.equals("time")) {
            path = "timings." + key;
        } else {
            path = category + "." + key;
        }

        try {
            if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
                game.getConfig().set(path, Boolean.parseBoolean(value));
            } else {
                try {
                    if (value.contains(".")) {
                        game.getConfig().set(path, Double.parseDouble(value));
                    } else {
                        game.getConfig().set(path, Integer.parseInt(value));
                    }
                } catch (NumberFormatException e) {
                    game.getConfig().set(path, value);
                }
            }

            sender.sendMessage(Component.text("Configuracion actualizada: " + path + " = " + value).color(NamedTextColor.GREEN));
            return true;
        } catch (Exception e) {
            sender.sendMessage(Component.text("Error al actualizar: " + e.getMessage()).color(NamedTextColor.RED));
            return false;
        }
    }

    private boolean handleReload(CommandSender sender) {
        game.getConfig().reloadConfig();
        sender.sendMessage(Component.text("Configuracion recargada desde el archivo").color(NamedTextColor.GREEN));
        return true;
    }

    private boolean handleStatus(CommandSender sender) {
        sender.sendMessage(Component.text("=== Estado UHC ===").color(NamedTextColor.GOLD));
        sender.sendMessage(Component.text("Fase: " + game.getCurrentPhase()).color(NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("Estado Timer: " + game.getTimer().getState()).color(NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("Tiempo transcurrido: " + TimeFormatter.formatMillis(game.getTimer().getElapsedMillis())).color(NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("Tiempo restante: " + TimeFormatter.formatMillis(game.getTimer().getRemainingMillis())).color(NamedTextColor.YELLOW));
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("=== Comandos UHC ===").color(NamedTextColor.GOLD));
        sender.sendMessage(Component.text("/uhc start").color(NamedTextColor.YELLOW).append(Component.text(" - Inicia el UHC").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc stop").color(NamedTextColor.YELLOW).append(Component.text(" - Detiene el UHC").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc pause").color(NamedTextColor.YELLOW).append(Component.text(" - Pausa el timer").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc resume").color(NamedTextColor.YELLOW).append(Component.text(" - Reanuda el timer").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc reset").color(NamedTextColor.YELLOW).append(Component.text(" - Resetea todo").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc time <set|add|remove> <tiempo>").color(NamedTextColor.YELLOW).append(Component.text(" - Ajusta tiempo").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc config gamerule <regla> <valor>").color(NamedTextColor.YELLOW).append(Component.text(" - Game rule").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc config <categoria> <clave> <valor>").color(NamedTextColor.YELLOW).append(Component.text(" - Config").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc reload").color(NamedTextColor.YELLOW).append(Component.text(" - Recarga config").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc status").color(NamedTextColor.YELLOW).append(Component.text(" - Estado").color(NamedTextColor.GRAY)));
    }

    @Nullable
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("start", "stop", "pause", "resume", "reset", "time", "config", "reload", "status"));
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("time")) {
                completions.addAll(Arrays.asList("set", "add", "remove"));
            } else if (args[0].equalsIgnoreCase("config")) {
                completions.addAll(Arrays.asList("gamerule", "time", "border", "messages", "sounds", "teleport"));
            }
        } else if (args.length == 3) {
            if (args[0].equalsIgnoreCase("config")) {
                String category = args[1].toLowerCase();
                switch (category) {
                    case "gamerule":
                        completions.addAll(Arrays.asList(
                            "naturalRegeneration", "announceAdvancements", "doPatrolSpawning",
                            "randomTickSpeed", "doTraderSpawning", "doInsomnia", "doDaylightCycle",
                            "doWeatherCycle", "keepInventory", "mobGriefing", "doMobSpawning",
                            "doFireTick", "commandBlockOutput", "logAdminCommands"
                        ));
                        break;
                    case "time":
                        completions.addAll(Arrays.asList(
                            "countdown_seconds", "announcement_interval_seconds",
                            "pvp_enable_at_seconds", "border_start_closing_at_seconds",
                            "border_close_duration_seconds", "deathmatch_start_at_seconds"
                        ));
                        break;
                    case "border":
                        completions.addAll(Arrays.asList(
                            "initial_size", "final_size", "nether_sync", "end_sync"
                        ));
                        break;
                    case "messages":
                        completions.addAll(Arrays.asList(
                            "countdown", "countdown_subtitle", "start", "start_subtitle",
                            "pvp_enabled", "pvp_enabled_subtitle", "border_closing",
                            "border_closing_subtitle", "deathmatch", "deathmatch_subtitle",
                            "announcement", "teleporting", "teleported", "error_no_world",
                            "error_teleport_failed", "actionbar_time"
                        ));
                        break;
                    case "sounds":
                        completions.addAll(Arrays.asList(
                            "countdown", "countdown_final", "start", "pvp_enabled",
                            "border_closing", "deathmatch", "announcement", "teleport"
                        ));
                        break;
                    case "teleport":
                        completions.addAll(Arrays.asList(
                            "time_of_day", "clear_inventory", "gamemode"
                        ));
                        break;
                }
            }
        } else if (args.length == 4) {
            if (args[0].equalsIgnoreCase("config")) {
                String category = args[1].toLowerCase();
                if (category.equals("gamerule")) {
                    String rule = args[2];
                    GameRule<?> gameRule = GameRule.getByName(rule);
                    if (gameRule != null) {
                        Class<?> type = gameRule.getType();
                        if (type == Boolean.class) {
                            completions.addAll(Arrays.asList("true", "false"));
                        }
                    }
                } else if (category.equals("border") && (args[2].equals("nether_sync") || args[2].equals("end_sync"))) {
                    completions.addAll(Arrays.asList("true", "false"));
                } else if (category.equals("teleport")) {
                    if (args[2].equals("clear_inventory")) {
                        completions.addAll(Arrays.asList("true", "false"));
                    } else if (args[2].equals("gamemode")) {
                        completions.addAll(Arrays.asList("SURVIVAL", "CREATIVE", "ADVENTURE", "SPECTATOR"));
                    }
                }
            }
        }

        List<String> result = new ArrayList<>();
        for (String completion : completions) {
            if (completion.toLowerCase().startsWith(args[args.length - 1].toLowerCase())) {
                result.add(completion);
            }
        }

        return result;
    }
}
