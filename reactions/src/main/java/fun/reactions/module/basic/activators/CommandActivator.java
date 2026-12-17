/*
 *  ReActions, Minecraft bukkit plugin
 *  (c)2012-2017, fromgate, fromgate@gmail.com
 *  http://dev.bukkit.org/server-mods/reactions/
 *
 *  This file is part of ReActions.
 *
 *  ReActions is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  ReActions is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with ReActions.  If not, see <http://www.gnorg/licenses/>.
 *
 */

package fun.reactions.module.basic.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.Variable;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.model.environment.context.DynamicContextVars;
import fun.reactions.util.Utils;
import fun.reactions.util.naming.Aliased;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.regex.Pattern;

@Aliased.Names("CMD")
public class CommandActivator extends Activator implements Activator.Matchable<CommandActivator.Input> {
    public static final ActivatorType.Typed<CommandActivator, Input> TYPE =
            ActivatorType.builder(CommandActivator.class, "COMMAND", CommandActivator::create)
                    .schema(ContextSchema.<Input>builder()
                            .player(Input::player)
                            .cancellable(Input::isCancelled, Input::setCancelled)
                            .var("prefix", Input::prefix)
                            .var("label", Input::label)
                            .var("command", Input::command)
                            .var("args", Input::joinedArgs)
                            .intVar("argscount", i -> i.args().size())
                            .var("arg0", Input::rawLabel)
                            .var("args0", Input::joinedArgs)
                            .dynamic(new DynamicContextVars<>() {
                                @Override
                                public boolean has(@NotNull Input input, @NotNull String path) {
                                    return resolve(input, path) != null;
                                }

                                @Override
                                public @Nullable String resolve(@NotNull Input input, @NotNull String path) {
                                    String key = path.toLowerCase(Locale.ROOT);
                                    if (key.startsWith("args")) {
                                        int index = DynamicContextVars.parsePositiveIndex(key, 4) - 1;
                                        if (index < 0) return null;
                                        List<String> args = input.args();
                                        return index < args.size() ? String.join(" ", args.subList(index, args.size())) : null;
                                    }
                                    if (key.startsWith("arg")) {
                                        int index = DynamicContextVars.parsePositiveIndex(key, 3) - 1;
                                        if (index < 0) return null;
                                        List<String> args = input.args();
                                        return index < args.size() ? args.get(index) : null;
                                    }
                                    return null;
                                }

                                @Override
                                public void materialize(@NotNull Input input, @NotNull Map<String, Variable> out) {
                                    List<String> args = input.args();
                                    for (int i = 0; i < args.size(); i++) {
                                        int j = i + 1;
                                        out.put("arg" + j, Variable.value(args.get(i)));
                                        out.put("args" + j, Variable.value(String.join(" ", args.subList(i, args.size()))));
                                    }
                                }
                            })
                            .build())
                    .build();
    // Full command
    private final String command;
    // Check just command?
    private final boolean checkExact;
    // Check it by start?
    private final boolean starts;
    // List of arguments, if not checkExact
    private final List<String> args;
    // Use regex?
    private final boolean useRegex;
    // Pattern if useRegex
    private final Pattern pattern;
    // Is console allowed to perform this command?
    private final boolean consoleAllowed;

    private CommandActivator(Logic base, String command, boolean starts, boolean useRegex, boolean consoleAllowed) {
        super(base);
        command = command == null ? "unknown" : command;
        this.command = command;
        Parameters cmdParams = Parameters.fromString(command);
        if (cmdParams.contains("cmd")) {
            this.args = new ArrayList<>();
            this.args.add(cmdParams.getString("cmd"));
            int i = 1;
            while (cmdParams.contains("arg" + i))
                this.args.add(cmdParams.getString("arg" + i++));
            this.checkExact = false;
            this.pattern = null;
        } else {
            this.args = null;
            this.checkExact = true;
            this.pattern = useRegex ? Pattern.compile(command) : null;
        }
        this.starts = starts;
        this.useRegex = useRegex;
        this.consoleAllowed = consoleAllowed;
    }

    public static CommandActivator create(Logic base, Parameters param) {
        String command = param.getString("command", param.originValue());
        boolean starts = param.getBoolean("starts", true);
        boolean useRegex = param.getBoolean("regex", false);
        boolean consoleAllowed = param.contains("console_allowed")
                ? param.getBoolean("console_allowed", true)
                : param.getBoolean("console", true);
        return new CommandActivator(base, command, starts, useRegex, consoleAllowed);
    }

    @Override
    public boolean matches(@NotNull Input input) {
        if (!consoleAllowed && input.sender() instanceof ConsoleCommandSender) return false;
        if (checkExact) {
            if (useRegex) {
                return pattern.matcher(input.command()).matches();
            }
            return starts
                    ? input.command().toLowerCase(Locale.ROOT).startsWith(command)
                    : command.equalsIgnoreCase(input.command());
        }
        List<String> inputArgs = input.args();
        if (args.size() != inputArgs.size() + 1) return false;
        if (!args.getFirst().equalsIgnoreCase(input.rawLabel())) return false;
        for (int i = 1; i <= inputArgs.size(); i++) {
            String arg = args.get(i);
            if (arg.equals("*")) continue;
            if (!arg.equalsIgnoreCase(inputArgs.get(i - 1))) return false;
        }
        return true;
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("regex", useRegex);
        cfg.set("command", command);
        cfg.set("console_allowed", consoleAllowed);
    }

    @Override
    public boolean isValid() {
        return !Utils.isStringEmpty(command);
    }

    public static final class Input {
        private final @Nullable Player player;
        private final @NotNull CommandSender sender;
        private final @NotNull String command;
        private boolean cancelled;
        private @Nullable String label;
        private @Nullable String prefix;
        private @Nullable String bareLabel;
        private @Nullable List<String> args;

        public Input(@Nullable Player player, @NotNull CommandSender sender, @NotNull String command) {
            this.player = player;
            this.sender = sender;
            this.command = command;
        }

        public @Nullable Player player() {
            return player;
        }

        public @NotNull CommandSender sender() {
            return sender;
        }

        public @NotNull String command() {
            return command;
        }

        public boolean isCancelled() {
            return cancelled;
        }

        public void setCancelled(boolean cancelled) {
            this.cancelled = cancelled;
        }

        public @NotNull String rawLabel() {
            ensureParsed();
            return label;
        }

        public @NotNull String prefix() {
            ensureLabelSplit();
            return prefix;
        }

        public @NotNull String label() {
            ensureLabelSplit();
            return bareLabel;
        }

        public @NotNull List<String> args() {
            ensureParsed();
            return args;
        }

        public @NotNull String joinedArgs() {
            return String.join(" ", args());
        }

        private void ensureParsed() {
            if (args != null) return;
            String[] split = command.split("\\s+");
            label = split[0];
            args = split.length <= 1
                    ? List.of()
                    : Arrays.asList(Arrays.copyOfRange(split, 1, split.length));
        }

        private void ensureLabelSplit() {
            if (prefix != null) return;
            ensureParsed();
            int colon = label.indexOf(':');
            if (colon == -1) {
                prefix = label;
                bareLabel = label;
            } else {
                prefix = label.substring(0, colon);
                bareLabel = label.substring(colon + 1);
            }
        }
    }
}
