package UHCPatata.uHCManager.commands;

import UHCPatata.uHCManager.game.UHCGame;
import UHCPatata.uHCManager.team.Team;
import UHCPatata.uHCManager.utils.TimeFormatter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameRule;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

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

            case "team":
                return handleTeam(sender, args);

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
            sender.sendMessage(Component.text("Establece el tiempo TRANSCURRIDO desde el inicio de la partida").color(NamedTextColor.YELLOW));
            sender.sendMessage(Component.text("Ejemplos:").color(NamedTextColor.GRAY));
            sender.sendMessage(Component.text("  /uhc time set 300   - Establece 5 minutos transcurridos").color(NamedTextColor.GRAY));
            sender.sendMessage(Component.text("  /uhc time add 1h    - Añade 1 hora al tiempo transcurrido").color(NamedTextColor.GRAY));
            sender.sendMessage(Component.text("  /uhc time remove 30 - Quita 30 segundos al tiempo transcurrido").color(NamedTextColor.GRAY));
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

        // Convert to snake_case if needed (e.g., doMobSpawning -> do_mob_spawning)
        String snakeCaseRuleName = ruleName.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
        NamespacedKey key = NamespacedKey.minecraft(snakeCaseRuleName);
        GameRule<?> gameRule = Registry.GAME_RULE.get(key);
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

    private boolean handleTeam(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Uso: /uhc team <create|delete|add|remove|color|list|info>").color(NamedTextColor.RED));
            return false;
        }

        String subCommand = args[1].toLowerCase();

        switch (subCommand) {
            case "create":
                return handleTeamCreate(sender, args);
            case "delete":
                return handleTeamDelete(sender, args);
            case "add":
                return handleTeamAdd(sender, args);
            case "remove":
                return handleTeamRemove(sender, args);
            case "color":
                return handleTeamColor(sender, args);
            case "list":
                return handleTeamList(sender);
            case "info":
                return handleTeamInfo(sender, args);
            default:
                sender.sendMessage(Component.text("Subcomando desconocido. Usa: create, delete, add, remove, color, list, info").color(NamedTextColor.RED));
                return false;
        }
    }

    private boolean handleTeamCreate(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Component.text("Uso: /uhc team create <nombre> [color]").color(NamedTextColor.RED));
            return false;
        }

        // Join all remaining args as team name (allows spaces)
        StringBuilder teamNameBuilder = new StringBuilder();
        int lastIndex = args.length;

        // Check if last arg is a color
        ChatColor color = ChatColor.WHITE;
        try {
            color = ChatColor.valueOf(args[args.length - 1].toUpperCase());
            lastIndex = args.length - 1;
        } catch (IllegalArgumentException ignored) {
            // Last arg is not a color, use default
        }

        for (int i = 2; i < lastIndex; i++) {
            if (i > 2) teamNameBuilder.append(" ");
            teamNameBuilder.append(args[i]);
        }

        String teamName = teamNameBuilder.toString();

        if (game.getTeamManager().createTeam(teamName, color)) {
            sender.sendMessage(Component.text("Equipo creado: ").color(NamedTextColor.GREEN)
                .append(Component.text(teamName).color(chatColorToNamedTextColor(color))));
            return true;
        } else {
            sender.sendMessage(Component.text("Error: Ya existe un equipo con ese nombre").color(NamedTextColor.RED));
            return false;
        }
    }

    private boolean handleTeamDelete(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Component.text("Uso: /uhc team delete <nombre>").color(NamedTextColor.RED));
            return false;
        }

        String teamName = String.join(" ", Arrays.copyOfRange(args, 2, args.length));

        if (game.getTeamManager().deleteTeam(teamName)) {
            sender.sendMessage(Component.text("Equipo eliminado: " + teamName).color(NamedTextColor.GREEN));
            return true;
        } else {
            sender.sendMessage(Component.text("Error: No existe un equipo con ese nombre").color(NamedTextColor.RED));
            return false;
        }
    }

    private boolean handleTeamAdd(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(Component.text("Uso: /uhc team add <equipo> <jugador>").color(NamedTextColor.RED));
            return false;
        }

        String playerName = args[args.length - 1];
        String teamName = String.join(" ", Arrays.copyOfRange(args, 2, args.length - 1));

        Player player = Bukkit.getPlayer(playerName);
        if (player == null) {
            sender.sendMessage(Component.text("Error: Jugador no encontrado").color(NamedTextColor.RED));
            return false;
        }

        if (game.getTeamManager().addPlayerToTeam(teamName, player.getUniqueId())) {
            sender.sendMessage(Component.text("Jugador " + player.getName() + " añadido al equipo " + teamName).color(NamedTextColor.GREEN));
            game.getTeamManager().addPlayerToScoreboardTeam(player);
            return true;
        } else {
            sender.sendMessage(Component.text("Error: No existe un equipo con ese nombre").color(NamedTextColor.RED));
            return false;
        }
    }

    private boolean handleTeamRemove(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(Component.text("Uso: /uhc team remove <equipo> <jugador>").color(NamedTextColor.RED));
            return false;
        }

        String playerName = args[args.length - 1];
        String teamName = String.join(" ", Arrays.copyOfRange(args, 2, args.length - 1));

        Player player = Bukkit.getPlayer(playerName);
        UUID playerId;
        if (player != null) {
            playerId = player.getUniqueId();
        } else {
            // Try to get offline player
            playerId = Bukkit.getOfflinePlayer(playerName).getUniqueId();
        }

        if (game.getTeamManager().removePlayerFromTeam(teamName, playerId)) {
            sender.sendMessage(Component.text("Jugador " + playerName + " removido del equipo " + teamName).color(NamedTextColor.GREEN));
            if (player != null) {
                game.getTeamManager().removePlayerFromScoreboardTeams(player);
            }
            return true;
        } else {
            sender.sendMessage(Component.text("Error: No existe un equipo con ese nombre o el jugador no está en el equipo").color(NamedTextColor.RED));
            return false;
        }
    }

    private boolean handleTeamColor(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(Component.text("Uso: /uhc team color <equipo> <color>").color(NamedTextColor.RED));
            return false;
        }

        String colorName = args[args.length - 1].toUpperCase();
        String teamName = String.join(" ", Arrays.copyOfRange(args, 2, args.length - 1));

        ChatColor color;
        try {
            color = ChatColor.valueOf(colorName);
        } catch (IllegalArgumentException e) {
            sender.sendMessage(Component.text("Error: Color inválido. Colores disponibles: RED, BLUE, GREEN, YELLOW, AQUA, etc.").color(NamedTextColor.RED));
            return false;
        }

        if (game.getTeamManager().setTeamColor(teamName, color)) {
            sender.sendMessage(Component.text("Color del equipo " + teamName + " cambiado a ").color(NamedTextColor.GREEN)
                .append(Component.text(colorName).color(chatColorToNamedTextColor(color))));
            return true;
        } else {
            sender.sendMessage(Component.text("Error: No existe un equipo con ese nombre").color(NamedTextColor.RED));
            return false;
        }
    }

    private boolean handleTeamList(CommandSender sender) {
        var teams = game.getTeamManager().getAllTeams();

        if (teams.isEmpty()) {
            sender.sendMessage(Component.text("No hay equipos creados").color(NamedTextColor.YELLOW));
            return true;
        }

        sender.sendMessage(Component.text("=== Equipos ===").color(NamedTextColor.GOLD));
        for (Team team : teams) {
            // Team header
            sender.sendMessage(Component.text("- ").color(NamedTextColor.GRAY)
                .append(Component.text(team.getName()).color(chatColorToNamedTextColor(team.getColor())))
                .append(Component.text(" (" + team.getMemberCount() + " jugadores)").color(NamedTextColor.GRAY)));

            // List members
            if (team.getMemberCount() > 0) {
                for (UUID memberId : team.getMembers()) {
                    Player player = Bukkit.getPlayer(memberId);
                    String playerName = player != null ? player.getName() : Bukkit.getOfflinePlayer(memberId).getName();
                    String status = player != null ? " \u2713" : " \u2717"; // ✓ or ✗
                    sender.sendMessage(Component.text("    " + playerName + status).color(NamedTextColor.DARK_GRAY));
                }
            }
        }
        return true;
    }

    private boolean handleTeamInfo(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Component.text("Uso: /uhc team info <nombre>").color(NamedTextColor.RED));
            return false;
        }

        String teamName = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        Team team = game.getTeamManager().getTeam(teamName);

        if (team == null) {
            sender.sendMessage(Component.text("Error: No existe un equipo con ese nombre").color(NamedTextColor.RED));
            return false;
        }

        sender.sendMessage(Component.text("=== Información del equipo ===").color(NamedTextColor.GOLD));
        sender.sendMessage(Component.text("Nombre: ").color(NamedTextColor.YELLOW)
            .append(Component.text(team.getName()).color(chatColorToNamedTextColor(team.getColor()))));
        sender.sendMessage(Component.text("Color: " + team.getColor().name()).color(NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("Miembros (" + team.getMemberCount() + "):").color(NamedTextColor.YELLOW));

        for (UUID memberId : team.getMembers()) {
            Player player = Bukkit.getPlayer(memberId);
            String playerName = player != null ? player.getName() : Bukkit.getOfflinePlayer(memberId).getName();
            String status = player != null ? " (Online)" : " (Offline)";
            sender.sendMessage(Component.text("  - " + playerName + status).color(NamedTextColor.GRAY));
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("=== Comandos UHC ===").color(NamedTextColor.GOLD));
        sender.sendMessage(Component.text("/uhc start").color(NamedTextColor.YELLOW).append(Component.text(" - Inicia el UHC").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc stop").color(NamedTextColor.YELLOW).append(Component.text(" - Detiene el UHC").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc pause").color(NamedTextColor.YELLOW).append(Component.text(" - Pausa el timer").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc resume").color(NamedTextColor.YELLOW).append(Component.text(" - Reanuda el timer").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc reset").color(NamedTextColor.YELLOW).append(Component.text(" - Resetea todo").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc time <set|add|remove> <tiempo>").color(NamedTextColor.YELLOW).append(Component.text(" - Ajusta tiempo transcurrido").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc config gamerule <regla> <valor>").color(NamedTextColor.YELLOW).append(Component.text(" - Game rule").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc config <categoria> <clave> <valor>").color(NamedTextColor.YELLOW).append(Component.text(" - Config").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc team <create|add|remove|color|list|info>").color(NamedTextColor.YELLOW).append(Component.text(" - Equipos").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc reload").color(NamedTextColor.YELLOW).append(Component.text(" - Recarga config").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/uhc status").color(NamedTextColor.YELLOW).append(Component.text(" - Estado").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("NOTA: Todos los tiempos son TRANSCURRIDOS desde el inicio").color(NamedTextColor.YELLOW));
    }

    @Nullable
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("start", "stop", "pause", "resume", "reset", "time", "config", "team", "reload", "status"));
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("time")) {
                completions.addAll(Arrays.asList("set", "add", "remove"));
            } else if (args[0].equalsIgnoreCase("config")) {
                completions.addAll(Arrays.asList("gamerule", "time", "border", "messages", "sounds", "teleport"));
            } else if (args[0].equalsIgnoreCase("team")) {
                completions.addAll(Arrays.asList("create", "delete", "add", "remove", "color", "list", "info"));
            }
        } else if (args.length >= 3) {
            if (args[0].equalsIgnoreCase("team")) {
                String teamSubCmd = args[1].toLowerCase();

                // For commands that need team name suggestions
                if (teamSubCmd.equals("delete") || teamSubCmd.equals("info")) {
                    // Suggest team names for all remaining args
                    for (var team : game.getTeamManager().getAllTeams()) {
                        completions.add(team.getName());
                    }
                } else if (teamSubCmd.equals("create") && args.length >= 4) {
                    // Last arg can be a color
                    completions.addAll(Arrays.asList("RED", "BLUE", "GREEN", "YELLOW", "AQUA", "LIGHT_PURPLE",
                                                     "WHITE", "GRAY", "DARK_RED", "DARK_BLUE", "DARK_GREEN",
                                                     "DARK_AQUA", "GOLD", "DARK_GRAY", "BLACK", "DARK_PURPLE"));
                } else if (teamSubCmd.equals("add")) {
                    // Try to reconstruct team name from previous args
                    String partialTeamName = String.join(" ", Arrays.copyOfRange(args, 2, args.length - 1)) + " " + args[args.length - 1];

                    // If we can find a matching team, suggest players
                    boolean foundTeam = false;
                    for (var team : game.getTeamManager().getAllTeams()) {
                        if (team.getName().equals(String.join(" ", Arrays.copyOfRange(args, 2, args.length - 1)))) {
                            // Suggest players
                            for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
                                completions.add(p.getName());
                            }
                            foundTeam = true;
                            break;
                        }
                    }

                    // If no team found yet, suggest team names
                    if (!foundTeam) {
                        for (var team : game.getTeamManager().getAllTeams()) {
                            completions.add(team.getName());
                        }
                    }
                } else if (teamSubCmd.equals("remove")) {
                    // Try to reconstruct team name
                    boolean foundTeam = false;
                    for (var team : game.getTeamManager().getAllTeams()) {
                        if (team.getName().equals(String.join(" ", Arrays.copyOfRange(args, 2, args.length - 1)))) {
                            // Suggest team members
                            for (UUID memberId : team.getMembers()) {
                                var offlinePlayer = org.bukkit.Bukkit.getOfflinePlayer(memberId);
                                if (offlinePlayer.getName() != null) {
                                    completions.add(offlinePlayer.getName());
                                }
                            }
                            foundTeam = true;
                            break;
                        }
                    }

                    if (!foundTeam) {
                        for (var team : game.getTeamManager().getAllTeams()) {
                            completions.add(team.getName());
                        }
                    }
                } else if (teamSubCmd.equals("color")) {
                    // Try to find matching team
                    boolean foundTeam = false;
                    for (var team : game.getTeamManager().getAllTeams()) {
                        if (team.getName().equals(String.join(" ", Arrays.copyOfRange(args, 2, args.length - 1)))) {
                            // Suggest colors
                            completions.addAll(Arrays.asList("RED", "BLUE", "GREEN", "YELLOW", "AQUA", "LIGHT_PURPLE",
                                                             "WHITE", "GRAY", "DARK_RED", "DARK_BLUE", "DARK_GREEN",
                                                             "DARK_AQUA", "GOLD", "DARK_GRAY", "BLACK", "DARK_PURPLE"));
                            foundTeam = true;
                            break;
                        }
                    }

                    if (!foundTeam) {
                        for (var team : game.getTeamManager().getAllTeams()) {
                            completions.add(team.getName());
                        }
                    }
                }
            }
        } else if (args.length == 3 && !args[0].equalsIgnoreCase("team")) {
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
                    // Convert to snake_case if needed
                    String snakeCaseRule = rule.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
                    NamespacedKey key = NamespacedKey.minecraft(snakeCaseRule);
                    GameRule<?> gameRule = Registry.GAME_RULE.get(key);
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

    private NamedTextColor chatColorToNamedTextColor(ChatColor chatColor) {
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
