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
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.enums.ClickType;
import fun.reactions.util.location.LocationUtils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// TODO Add Hand
public class SignActivator extends Activator {

    private final List<String> maskLines;
    private final ClickType click;

    private SignActivator(Logic base, ClickType click, List<String> maskLines) {
        super(base);
        this.click = click;
        this.maskLines = maskLines;
    }

    public static SignActivator create(Logic base, Parameters p) {
        ClickType click = ClickType.getByName(p.getString("click-type", "ANY"));
        List<String> maskLines = new ArrayList<>();
        for (String key : p.keyedList("sign-mask")) {
            maskLines.add(p.getString(key, ""));
        }
        return new SignActivator(base, click, maskLines);
    }

    private boolean checkMask(String[] sign) {
        if (maskLines.isEmpty()) return false;
        int emptyLines = 0;
        for (int i = 0; i < Math.min(4, maskLines.size()); i++) {
            if (maskLines.get(i).isEmpty()) {
                emptyLines++;
                continue;
            }
            if (!ChatColor.translateAlternateColorCodes('&', maskLines.get(i))
                    .equalsIgnoreCase(ChatColor.translateAlternateColorCodes('&', sign[i]))) {
                return false;
            }
        }
        return emptyLines < 4;
    }

    private boolean matches(String[] lines, boolean leftClick) {
        return !click.checkRight(leftClick) && checkMask(lines);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("sign-mask", maskLines);
        cfg.set("click-type", click.name());
    }

    @Override
    public boolean isValid() {
        if (maskLines == null || maskLines.isEmpty()) {
            return false;
        }
        int emptyLines = 0;
        for (int i = 0; i < Math.min(4, maskLines.size()); i++) {
            if (maskLines.get(i).isEmpty()) {
                emptyLines++;
            }
        }
        return emptyLines > 0;
    }

    public static final class Type implements ActivatorType.Typed<SignActivator, Input> {
        private static final ContextSchema<Input> SCHEMA = buildSchema();

        private static ContextSchema<Input> buildSchema() {
            ContextSchema.Builder<Input> builder = ContextSchema.<Input>builder()
                    .player(Input::player)
                    .cancellable(Input::isCancelled, Input::setCancelled)
                    .var("sign_loc", i -> LocationUtils.locationToString(i.location()))
                    .location("sign_location", Input::location)
                    .var("click", i -> i.leftClick() ? "left" : "right");
            for (int i = 0; i < 4; i++) {
                int index = i;
                builder.optionalVar(
                        "sign_line" + (i + 1),
                        input -> index < input.signLines().length ? input.signLines()[index] : null
                );
            }
            return builder.build();
        }

        private final Set<SignActivator> activators = new LinkedHashSet<>();

        @Override
        public @NotNull String getName() {
            return "SIGN";
        }

        @Override
        public @NotNull Class<SignActivator> getActivatorClass() {
            return SignActivator.class;
        }

        @Override
        public @NotNull ContextSchema<Input> getContextSchema() {
            return SCHEMA;
        }

        @Override
        public boolean matches(@NotNull SignActivator activator, @NotNull Input input) {
            return activator.matches(input.signLines(), input.leftClick());
        }

        @Override
        public @NotNull Activator createActivator(@NotNull Logic logic, @NotNull Parameters params) {
            return create(logic, params);
        }

        @Override
        public void include(@NotNull Activator activator) {
            activators.add((SignActivator) activator);
        }

        @Override
        public void discard(@NotNull Activator activator) {
            activators.remove((SignActivator) activator);
        }

        public boolean trigger(
                @NotNull Player player,
                @NotNull String[] lines,
                @NotNull Location location,
                boolean leftClick
        ) {
            List<SignActivator> matched = new ArrayList<>();
            for (SignActivator activator : activators) {
                if (activator.matches(lines, leftClick)) matched.add(activator);
            }
            if (matched.isEmpty()) return false;
            Input input = new Input(player, lines, location, leftClick);
            ActivatorsManager.executeLogic(SCHEMA, input, matched);
            return input.isCancelled();
        }
    }

    public static final class Input {
        private final @NotNull Player player;
        private final @NotNull String[] signLines;
        private final @NotNull Location location;
        private final boolean leftClick;
        private boolean cancelled;

        public Input(
                @NotNull Player player,
                @NotNull String[] signLines,
                @NotNull Location location,
                boolean leftClick
        ) {
            this.player = player;
            this.signLines = signLines;
            this.location = location;
            this.leftClick = leftClick;
        }

        public @NotNull Player player() {
            return player;
        }

        public @NotNull String[] signLines() {
            return signLines;
        }

        public @NotNull Location location() {
            return location;
        }

        public boolean leftClick() {
            return leftClick;
        }

        public boolean isCancelled() {
            return cancelled;
        }

        public void setCancelled(boolean cancelled) {
            this.cancelled = cancelled;
        }
    }
}
