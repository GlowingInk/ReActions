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
import fun.reactions.model.activators.ActivatorsManager;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.Variable;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.model.environment.context.DynamicContextVars;
import fun.reactions.util.Utils;
import fun.reactions.util.naming.Aliased;
import fun.reactions.util.num.NumberUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

@Aliased.Names("MSG")
public class MessageActivator extends Activator {

    private final CheckType type;
    private final Source source;
    private final String mask;

    private MessageActivator(Logic base, CheckType type, Source source, String mask) {
        super(base);
        this.type = type;
        this.source = source;
        this.mask = mask;
    }

    public static MessageActivator create(Logic base, Parameters param) {
        CheckType type = CheckType.getByName(param.getString("type", "EQUAL"));
        Source source = Source.getByName(param.getString("source", "CHAT_INPUT"));
        String mask = param.getString("mask", "Message mask");
        return new MessageActivator(base, type, source, mask);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("mask", mask);
        cfg.set("type", type.name());
        cfg.set("source", source.name());
    }

    @Override
    public boolean isValid() {
        return !Utils.isStringEmpty(mask);
    }

    private boolean filter(String message) {
        return switch (type) {
            case CONTAINS -> message.toLowerCase(Locale.ROOT).contains(this.mask.toLowerCase(Locale.ROOT));
            case END -> message.toLowerCase(Locale.ROOT).endsWith(this.mask.toLowerCase(Locale.ROOT));
            case EQUAL -> message.equalsIgnoreCase(this.mask);
            case REGEX -> message.matches(this.mask);
            case START -> message.toLowerCase(Locale.ROOT).startsWith(this.mask.toLowerCase(Locale.ROOT));
        };
    }

    public static final class Type implements ActivatorType.Typed<MessageActivator, Input> {
        private static final Pattern NOT_D = Pattern.compile("\\D+");

        private static final ContextSchema<Input> SCHEMA = ContextSchema.<Input>builder()
                .player(Input::player)
                .cancellable(Input::isCancelled, Input::setCancelled)
                .var("message", Input::message, Input::setMessage)
                .dynamic(new DynamicContextVars<>() {
                    @Override
                    public boolean has(@NotNull Input input, @NotNull String path) {
                        return resolve(input, path) != null;
                    }

                    @Override
                    public @Nullable String resolve(@NotNull Input input, @NotNull String path) {
                        String key = path.toLowerCase(Locale.ROOT);
                        return switch (key) {
                            case "word-count" -> Integer.toString(input.info().words.size());
                            case "num-count" -> Integer.toString(input.info().nums.size());
                            case "int-count" -> Integer.toString(input.info().ints.size());
                            default -> resolveIndexed(input, key);
                        };
                    }

                    @Override
                    public void materialize(@NotNull Input input, @NotNull Map<String, Variable> out) {
                        MessageInfo info = input.info();
                        for (int i = 0; i < info.words.size(); i++) {
                            int j = i + 1;
                            String word = info.words.get(i);
                            out.put("word" + j, Variable.value(word));
                            out.put("wnum" + j, Variable.value(NOT_D.matcher(word).replaceAll("")));
                            out.put("num" + j, Variable.value(info.nums.size() > i ? info.nums.get(i) : ""));
                            out.put("int" + j, Variable.value(info.ints.size() > i ? info.ints.get(i) : ""));
                        }
                        out.put("word-count", Variable.value(Integer.toString(info.words.size())));
                        out.put("num-count", Variable.value(Integer.toString(info.nums.size())));
                        out.put("int-count", Variable.value(Integer.toString(info.ints.size())));
                    }
                })
                .build();

        private final Map<Source, List<MessageActivator>> activators = new EnumMap<>(Source.class);

        public Type() {
            for (Source source : Source.values()) {
                activators.put(source, new CopyOnWriteArrayList<>());
            }
        }

        private static @Nullable String resolveIndexed(@NotNull Input input, @NotNull String key) {
            if (key.startsWith("word")) {
                int index = DynamicContextVars.parsePositiveIndex(key, 4) - 1;
                if (index < 0) return null;
                MessageInfo info = input.info();
                return index < info.words.size() ? info.words.get(index) : null;
            }
            if (key.startsWith("wnum")) {
                int index = DynamicContextVars.parsePositiveIndex(key, 4) - 1;
                if (index < 0) return null;
                MessageInfo info = input.info();
                return index < info.words.size() ? NOT_D.matcher(info.words.get(index)).replaceAll("") : null;
            }
            if (key.startsWith("num")) {
                int index = DynamicContextVars.parsePositiveIndex(key, 3) - 1;
                if (index < 0) return null;
                MessageInfo info = input.info();
                if (index >= info.words.size()) return null;
                return index < info.nums.size() ? info.nums.get(index) : "";
            }
            if (key.startsWith("int")) {
                int index = DynamicContextVars.parsePositiveIndex(key, 3) - 1;
                if (index < 0) return null;
                MessageInfo info = input.info();
                if (index >= info.words.size()) return null;
                return index < info.ints.size() ? info.ints.get(index) : "";
            }
            return null;
        }

        @Override
        public @NotNull String getName() {
            return "MESSAGE";
        }

        @Override
        public @NotNull Class<MessageActivator> getActivatorClass() {
            return MessageActivator.class;
        }

        @Override
        public @NotNull ContextSchema<Input> getContextSchema() {
            return SCHEMA;
        }

        @Override
        public boolean matches(@NotNull MessageActivator activator, @NotNull Input input) {
            return (activator.source == Source.ALL || activator.source == input.source()) &&
                    activator.filter(input.message());
        }

        @Override
        public @NotNull Activator createActivator(@NotNull Logic logic, @NotNull Parameters params) {
            return create(logic, params);
        }

        @Override
        public void include(@NotNull Activator activator) {
            MessageActivator message = (MessageActivator) activator;
            activators.get(message.source).add(message);
        }

        @Override
        public void discard(@NotNull Activator activator) {
            MessageActivator message = (MessageActivator) activator;
            activators.get(message.source).remove(message);
        }

        public @Nullable Input trigger(
                @Nullable CommandSender sender,
                @NotNull Source source,
                @NotNull String message
        ) {
            MessageActivator activator = find(source, message);
            if (activator == null && source != Source.ALL) activator = find(Source.ALL, message);
            if (activator == null) return null;
            Input input = new Input(sender instanceof Player player ? player : null, source, message);
            ActivatorsManager.executeLogic(SCHEMA, input, List.of(activator));
            return input;
        }

        private @Nullable MessageActivator find(@NotNull Source source, @NotNull String message) {
            for (MessageActivator activator : activators.get(source)) {
                if (activator.filter(message)) return activator;
            }
            return null;
        }
    }

    public enum CheckType {
        REGEX,
        CONTAINS,
        EQUAL,
        START,
        END;

        public static CheckType getByName(String name) {
            if (name.equalsIgnoreCase("contain")) return CheckType.CONTAINS;
            if (name.equalsIgnoreCase("equals")) return CheckType.EQUAL;
            for (CheckType t : CheckType.values()) {
                if (t.name().equalsIgnoreCase(name)) return t;
            }
            return CheckType.EQUAL;
        }

        public static boolean isValid(String name) {
            for (CheckType t : CheckType.values()) {
                if (t.name().equalsIgnoreCase(name)) return true;
            }
            return false;
        }
    }

    public enum Source {
        ALL,
        CHAT_INPUT,
        CONSOLE_INPUT,
        CHAT_OUTPUT, // TODO Doesn't work; should probably just be removed
        LOG_OUTPUT;
        //ANSWER;

        public static Source getByName(String name) {
            for (Source source : Source.values()) {
                if (source.name().equalsIgnoreCase(name)) return source;
            }
            return Source.ALL;
        }

        public static boolean isValid(String name) {
            for (Source source : Source.values()) {
                if (source.name().equalsIgnoreCase(name)) return true;
            }
            return false;
        }
    }

    public static final class Input {
        private final @Nullable Player player;
        private final @NotNull Source source;
        private @NotNull String message;
        private boolean cancelled;
        private @Nullable MessageInfo info;

        public Input(@Nullable Player player, @NotNull Source source, @NotNull String message) {
            this.player = player;
            this.source = source;
            this.message = message;
        }

        public @Nullable Player player() {
            return player;
        }

        public @NotNull Source source() {
            return source;
        }

        public @NotNull String message() {
            return message;
        }

        public void setMessage(@NotNull String message) {
            this.message = message;
            this.info = null;
        }

        public boolean isCancelled() {
            return cancelled;
        }

        public void setCancelled(boolean cancelled) {
            this.cancelled = cancelled;
        }

        private @NotNull MessageInfo info() {
            if (info == null) {
                info = new MessageInfo(message.split(" "));
            }
            return info;
        }
    }

    private static final class MessageInfo {
        private final List<String> words;
        private final List<String> nums;
        private final List<String> ints;

        private MessageInfo(String[] args) {
            if (args.length > 0) {
                this.words = Arrays.asList(args);
                this.nums = new ArrayList<>(0);
                this.ints = new ArrayList<>(0);
                for (String arg : args) {
                    if (NumberUtils.IS_NUMBER.test(arg)) {
                        nums.add(arg);
                        if (NumberUtils.IS_INTEGER.test(arg)) {
                            ints.add(arg);
                        }
                    }
                }
            } else {
                this.words = List.of();
                this.nums = List.of();
                this.ints = List.of();
            }
        }
    }
}
