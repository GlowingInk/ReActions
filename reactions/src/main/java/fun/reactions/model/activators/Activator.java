package fun.reactions.model.activators;

import fun.reactions.model.Logic;
import fun.reactions.model.environment.Environment;
import fun.reactions.model.environment.Variables;
import fun.reactions.model.environment.context.ContextSchema;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.jetbrains.annotations.NotNull;

public abstract class Activator {
    protected final Logic logic;

    public Activator(@NotNull Logic logic) {
        this.logic = logic;
    }

    public final <C> void executeLogic(
            @NotNull ContextSchema<C> schema,
            @NotNull C context,
            @NotNull Variables variables
    ) {
        logic.execute(new Environment(
                logic.getPlatform(),
                logic.getName(),
                variables,
                schema.player(context),
                0,
                schema.async(context)
        ));
    }

    /**
     * Get activator logic
     *
     * @return Related activator logic
     */
    public final @NotNull Logic getLogic() {
        return logic;
    }

    /**
     * Save activator to config with actions, reactions and flags
     *
     * @param cfg Section of activator
     */
    public final void saveActivator(@NotNull ConfigurationSection cfg) {
        saveOptions(cfg);
        logic.save(cfg);
    }

    /**
     * Save activator options to the config
     *
     * @param cfg Section of activator
     */
    public void saveOptions(@NotNull ConfigurationSection cfg) {
        // Sometimes we don't need that
    }

    /**
     * TODO: Validation on creation instead
     * Check if trigger is valid
     *
     * @return Is trigger valid
     */
    public boolean isValid() {
        return true;
    }

    @Override
    public int hashCode() {
        return logic.hashCode();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(logic.getGroup()).append(", ").append(logic.getName()).append(" [").append(getClass().getSimpleName()).append("]");
        sb.append(' ').append(logic);
        var infoCfg = new MemoryConfiguration();
        saveOptions(infoCfg);
        sb.append(' ').append(infoCfg);
        return sb.toString();
    }

    /**
     * Implemented by activators that match against a typed context, allowing {@code ActivatorType.builder}
     * to infer both the context type and matcher from {@code ::matches}.
     */
    public interface Matchable<C> {
        boolean matches(@NotNull C context);
    }
}
