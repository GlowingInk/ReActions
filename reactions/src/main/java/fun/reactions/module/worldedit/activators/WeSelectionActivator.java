package fun.reactions.module.worldedit.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.activators.Activator;
import fun.reactions.model.activators.type.ActivatorType;
import fun.reactions.model.environment.context.ContextSchema;
import fun.reactions.module.worldedit.external.WeSelection;
import fun.reactions.util.naming.Aliased;
import fun.reactions.util.parameter.Parameters;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

@Aliased.Names({"WE_SELECTION_REGION", "WESELECTION"})
public class WeSelectionActivator extends Activator implements Activator.Matchable<WeSelectionActivator.Input> {
    public static final ActivatorType.Typed<WeSelectionActivator, Input> TYPE =
            ActivatorType.builder(WeSelectionActivator.class, "WE_SELECTION", WeSelectionActivator::create)
                    .schema(ContextSchema.<Input>builder()
                            .player(Input::player)
                            .cancellable(Input::isCancelled, Input::setCancelled)
                            .optionalVar("seltype", i -> i.selection().isValid() ? i.selection().selType() : null)
                            .optionalVar("world", i -> {
                                if (!i.selection().isValid()) return null;
                                World w = i.selection().world();
                                return w != null ? w.getName() : "";
                            })
                            .optionalVar("selblocks", i -> i.selection().isValid() ? Integer.toString(i.selection().area()) : null)
                            .optionalVar("region", i -> i.selection().isValid() ? i.selection().region() : null)
                            .build())
                    .build();

    private final int maxBlocks;
    private final int minBlocks;
    private final String typeSelection;

    private WeSelectionActivator(Logic base, int maxBlocks, int minBlocks, String typeSelection) {
        super(base);
        this.maxBlocks = maxBlocks;
        this.minBlocks = minBlocks;
        this.typeSelection = typeSelection;
    }

    public static WeSelectionActivator create(Logic base, Parameters param) {
        int minBlocks = param.getInteger("min-blocks", 0);
        int maxBlocks = param.getInteger("max-blocks", Integer.MAX_VALUE);
        String typeSelection = param.getString("type", "ANY");
        return new WeSelectionActivator(base, minBlocks, maxBlocks, typeSelection);
    }

    @Override
    public boolean matches(@NotNull Input input) {
        WeSelection selection = input.selection();
        if (!selection.isValid()) return false;
        int selectionBlocks = selection.area();
        if (selectionBlocks < minBlocks) return false;
        if (selectionBlocks > maxBlocks && maxBlocks != 0) return false;
        String selType = selection.selType();
        if (!checkTypeSelection(selType)) return false;
        String region = selection.region();
        return region != null && !region.isEmpty();
    }

    private boolean checkTypeSelection(String selType) {
        return typeSelection.isEmpty() || typeSelection.equalsIgnoreCase("ANY") || typeSelection.equalsIgnoreCase(selType);
    }

    @Override
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        cfg.set("min-blocks", minBlocks);
        cfg.set("max-blocks", maxBlocks);
        cfg.set("type", typeSelection);
    }

    public static final class Input {
        private final @NotNull Player player;
        private final @NotNull WeSelection selection;
        private boolean cancelled;

        public Input(@NotNull Player player, @NotNull WeSelection selection) {
            this.player = player;
            this.selection = selection;
        }

        public @NotNull Player player() {
            return player;
        }

        public @NotNull WeSelection selection() {
            return selection;
        }

        public boolean isCancelled() {
            return cancelled;
        }

        public void setCancelled(boolean cancelled) {
            this.cancelled = cancelled;
        }
    }
}
