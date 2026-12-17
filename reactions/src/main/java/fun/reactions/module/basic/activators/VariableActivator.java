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
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.util.Utils;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class VariableActivator extends Activator implements Activator.Matchable<VariableActivator.Input> {
    public static final ActivatorType.Typed<VariableActivator, Input> TYPE =
            ActivatorType.builder(VariableActivator.class, "VARIABLE", VariableActivator::create)
                    .schema(ContextSchema.<Input>builder()
                            .player(Input::player)
                            .var("var-id", Input::variableId)
                            .var("var-old", Input::prevValue)
                            .var("var-new", Input::newValue)
                            .build())
                    .build();

    private final String id;
    private final boolean personal;

    private VariableActivator(Logic base, String id, boolean personal) {
        super(base);
        this.id = id;
        this.personal = personal;
    }

    public static VariableActivator create(Logic base, Parameters param) {
        String id = param.getString("variable-id", "UnknownVariable");
        boolean personal = param.getBoolean("personal", false);
        return new VariableActivator(base, id, personal);
    }

    @Override
    public boolean matches(@NotNull Input input) {
        if (!this.id.equalsIgnoreCase(input.variableId())) return false;
        return !personal || input.player() == null;
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("variable-id", id);
        cfg.set("personal", personal);
    }

    @Override
    public boolean isValid() {
        return !Utils.isStringEmpty(id);
    }

    public record Input(
            @Nullable Player player,
            @NotNull String variableId,
            @NotNull String newValue,
            @NotNull String prevValue
    ) { }
}
