package fun.reactions.events.listeners;

import fun.reactions.ReActions;
import fun.reactions.holders.PlayerRespawner;
import fun.reactions.holders.Teleporter;
import fun.reactions.model.environment.Variable;
import fun.reactions.model.environment.Variables;
import fun.reactions.model.environment.variables.EntityLiveVariable;
import fun.reactions.module.basic.activators.*;
import fun.reactions.module.vault.external.RaVault;
import fun.reactions.util.Rng;
import fun.reactions.util.TemporaryOp;
import fun.reactions.util.Utils;
import fun.reactions.util.block.BlockUtils;
import fun.reactions.util.enums.DeathCause;
import fun.reactions.util.mob.EntityLinks;
import fun.reactions.util.mob.EntityUtils;
import fun.reactions.util.mob.MobSpawn;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.data.type.Switch;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryInteractEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class BukkitListener implements Listener {
    private final ReActions.Platform platform;
    private final MoveListener moveListener;

    public BukkitListener(@NotNull ReActions.Platform platform, @NotNull MoveListener moveListener) {
        this.platform = platform;
        this.moveListener = moveListener;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        platform.getActivators().activate(PickupItemActivator.TYPE, event);
        if (event.isCancelled()) return;
        triggerItemHold(player);
        triggerItemWear(player);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerAttack(EntityDamageByEntityEvent event) {
        if (!(EntityUtils.getDamagerEntity(event) instanceof Player damager)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        playGrowl(damager);
        if (target.getType() == EntityType.PLAYER) {
            long time = System.currentTimeMillis();
            damager.setMetadata("reactions-pvp-time", new FixedMetadataValue(platform.getPlugin(), time));
            target.setMetadata("reactions-pvp-time", new FixedMetadataValue(platform.getPlugin(), time));
        }
        platform.getActivators().activate(MobDamageActivator.TYPE, event);
    }

    private static void playGrowl(LivingEntity entity) {
        if (!entity.hasMetadata("ReActions-growl")) return;
        String growl = entity.getMetadata("ReActions-growl").getFirst().asString();
        if (Utils.isStringEmpty(growl)) return;
        Utils.soundPlay(entity.getLocation(), growl);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        platform.getActivators().activate(TeleportActivator.TYPE, event);
    }

    @EventHandler
    public void onInteractAtEntity(PlayerInteractAtEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getRightClicked().getType() != EntityType.ARMOR_STAND) return;
        platform.getActivators().activate(MobClickActivator.TYPE, event);
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        // TODO: That's not really good solution
        try {
            if (!(platform.getActivatorTypes().get(MessageActivator.class) instanceof MessageActivator.Type type)) return;
            MessageActivator.Input result = type.trigger(
                    event.getPlayer(),
                    MessageActivator.Source.CHAT_INPUT,
                    event.getMessage()
            );
            if (result == null) return;
            if (result.isCancelled()) event.setCancelled(true);
            if (!result.message().equals(event.getMessage())) event.setMessage(result.message());
            // TODO: setFormat
        } catch (IllegalStateException ignore) {
            platform.logger().error(
                    "Failed to run something from the MESSAGE activator type." +
                    "Player chat is running in async thread. Because of that you should use " +
                    "additional FUNCTION activator in some cases, like teleportation, setting blocks etc."
            );
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onServerCommand(ServerCommandEvent event) {
        CommandActivator.Input input = new CommandActivator.Input(null, event.getSender(), event.getCommand());
        platform.getActivators().activate(CommandActivator.TYPE, input);
        if (input.isCancelled()) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        CommandActivator.Input input = new CommandActivator.Input(
                event.getPlayer(),
                event.getPlayer(),
                event.getMessage().substring(1)
        );
        platform.getActivators().activate(CommandActivator.TYPE, input);
        if (input.isCancelled()) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onItemHeld(PlayerItemHeldEvent event) {
        platform.getActivators().activate(ItemHeldActivator.TYPE, event);
        if (!event.isCancelled()) {
            triggerItemHold(event.getPlayer());
            triggerItemWear(event.getPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryInteract(InventoryInteractEvent event) {
        triggerItemHold((Player) event.getWhoClicked());
        triggerItemWear((Player) event.getWhoClicked());
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryClose(InventoryCloseEvent event) {
        triggerItemHold((Player) event.getPlayer());
        triggerItemWear((Player) event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        PlayerRespawner.addPlayerRespawn(event);
        Player deadPlayer = event.getEntity();
        Player killerPlayer = EntityUtils.getKillerPlayer(deadPlayer.getLastDamageCause());
        if (killerPlayer != null) {
            platform.getActivators().activate(
                    PvpKillActivator.TYPE,
                    new PvpKillActivator.Input(killerPlayer, deadPlayer)
            );
        }
        LivingEntity killer = EntityUtils.getKillerEntity(deadPlayer.getLastDamageCause());
        DeathCause cause = killer == null ? DeathCause.OTHER : (killer instanceof Player ? DeathCause.PVP : DeathCause.PVE);
        platform.getActivators().activate(
                DeathActivator.TYPE,
                new DeathActivator.Input(killer, deadPlayer, cause)
        );
    }

    @EventHandler(ignoreCancelled = true)
    public void onItemConsume(PlayerItemConsumeEvent event) {
        platform.getActivators().activate(ConsumeActivator.TYPE, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerClickMob(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        ItemClickActivator.Input itemInput = new ItemClickActivator.Input(
                player,
                event.getHand() == EquipmentSlot.HAND
                        ? player.getInventory().getItemInMainHand()
                        : player.getInventory().getItemInOffHand(),
                event.getHand()
        );
        platform.getActivators().activate(ItemClickActivator.TYPE, itemInput);
        if (itemInput.isCancelled()) {
            event.setCancelled(true);
            return;
        }

        if (event.getHand() != EquipmentSlot.HAND) return;
        if (!(event.getRightClicked() instanceof LivingEntity)) return;
        platform.getActivators().activate(MobClickActivator.TYPE, event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLinkedEntityClick(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        EntityLinks.fire(event.getRightClicked(), EntityLinks.Trigger.CLICK, event.getPlayer(), Variables::new);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        // TODO: Set respawn location
        PlayerRespawner.triggerPlayerRespawn(event.getPlayer(), event.getRespawnLocation());
        platform.getMovement().onMove(event.getPlayer(), event.getPlayer().getLocation(), event.getRespawnLocation());
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        List<ItemStack> stacks = MobSpawn.getMobDrop(event.getEntity());
        if (stacks != null && !stacks.isEmpty()) {
            event.getDrops().clear();
            event.getDrops().addAll(stacks);
        }

        if (event.getEntity().hasMetadata("ReActions-xp")) {
            int xp = Rng.nextIntRanged(event.getEntity().getMetadata("ReActions-xp").getFirst().asString());
            event.setDroppedExp(xp);
        }

        EntityDamageEvent lastDamage = event.getEntity().getLastDamageCause();
        LivingEntity killerEntity = EntityUtils.getKillerEntity(lastDamage);
        Player killer = killerEntity instanceof Player p ? p : null;
        EntityLinks.fire(event.getEntity(), EntityLinks.Trigger.DEATH, killer, () -> {
            Variables vars = new Variables();
            if (killerEntity != null) vars.setVariable("killer", new EntityLiveVariable(killerEntity));
            return vars;
        });
        if (killer == null) return;

        platform.getActivators().activate(
                MobKillActivator.TYPE,
                new MobKillActivator.Input(killer, event.getEntity())
        );
        if (event.getEntity().hasMetadata("ReActions-money") && RaVault.isEconomyConnected()) {
            int money = Rng.nextIntRanged(event.getEntity().getMetadata("ReActions-money").getFirst().asString());
            RaVault.creditAccount(killer.getName(), "", Double.toString(money), "");
        }
        if (event.getEntity().hasMetadata("ReActions-activator")) {
            String exec = event.getEntity().getMetadata("ReActions-activator").getFirst().asString();
            FunctionActivator.trigger(killer, exec, new Variables());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLinkedEntityDamage(EntityDamageEvent event) {
        Entity victim = event.getEntity();
        Entity attacker = null;
        if (event instanceof EntityDamageByEntityEvent evDmg) {
            LivingEntity damagerLiving = EntityUtils.getDamagerEntity(evDmg);
            attacker = damagerLiving != null ? damagerLiving : evDmg.getDamager();
        }
        Entity resolvedAttacker = attacker;

        EntityLinks.fire(victim, EntityLinks.Trigger.DAMAGED, resolvedAttacker instanceof Player p ? p : null, () -> {
            Variables vars = damageVars(event);
            if (resolvedAttacker != null) vars.setVariable("damager", new EntityLiveVariable(resolvedAttacker));
            return vars;
        });

        if (resolvedAttacker != null) {
            EntityLinks.fire(resolvedAttacker, EntityLinks.Trigger.ATTACK, victim instanceof Player p ? p : null, () -> {
                Variables vars = damageVars(event);
                vars.setVariable("target", new EntityLiveVariable(victim));
                return vars;
            });
        }
    }

    private static @NotNull Variables damageVars(@NotNull EntityDamageEvent event) {
        Variables vars = new Variables();
        vars.setVariable("damage", Variable.value(Double.toString(event.getDamage())));
        vars.setVariable("cause", Variable.value(event.getCause()));
        return vars;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamageByMob(EntityDamageByEntityEvent event) {
        LivingEntity damager = EntityUtils.getDamagerEntity(event);
        if (damager == null || !damager.hasMetadata("ReActions-dmg")) return;
        double dmg = damager.getMetadata("ReActions-dmg").getFirst().asDouble();
        if (dmg < 0) return;
        event.setDamage(event.getDamage() * dmg);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerDamage(EntityDamageEvent event) {
        if (event.getEntity().getType() != EntityType.PLAYER) return;
        if (event.getCause() == EntityDamageEvent.DamageCause.CUSTOM && Math.round(event.getDamage()) == 0) return; // FIXME Why?
        if (event instanceof EntityDamageByEntityEvent evdmg) {
            platform.getActivators().activate(DamageByMobActivator.TYPE, evdmg);
        } else if (event instanceof EntityDamageByBlockEvent evdmg && evdmg.getDamager() != null) {
            platform.getActivators().activate(DamageByBlockActivator.TYPE, evdmg);
        }
        platform.getActivators().activate(DamageActivator.TYPE, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobCry(EntityDamageEvent event) {
        if ((event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) && (event.getCause() != EntityDamageEvent.DamageCause.PROJECTILE))
            return;
        if (event.getEntityType() == EntityType.PLAYER) return;
        if (!(event.getEntity() instanceof LivingEntity le)) return;
        if (!le.hasMetadata("ReActions-cry")) return;
        String cry = le.getMetadata("ReActions-cry").getFirst().asString();
        if (cry.isEmpty()) return;
        if (!(event instanceof EntityDamageByEntityEvent evdmg)) return;
        if (evdmg.getDamager() instanceof Projectile prj) {
            LivingEntity shooter = EntityUtils.getEntityFromProjectile(prj.getShooter());
            if (!(shooter instanceof Player)) return;
        } else if (evdmg.getDamager().getType() != EntityType.PLAYER) return;
        Utils.soundPlay(le.getLocation(), cry);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        TemporaryOp.removeOp(player);
        moveListener.initLocation(player);

        platform.getActivators().activate(JoinActivator.TYPE, event);
        platform.getMovement().onMove(player, null, player.getLocation());
        platform.getActivators().activate(CuboidActivator.TYPE, player);
        triggerItemHold(player);
        triggerItemWear(player);
    }

    @EventHandler
    public void onSignClick(PlayerInteractEvent event) {
        if (event.getAction() != Action.LEFT_CLICK_BLOCK && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!BlockUtils.isSign(event.getClickedBlock())) return;
        Sign sign = (Sign) event.getClickedBlock().getState();
        if (
                platform.getActivatorTypes().get(SignActivator.class) instanceof SignActivator.Type type &&
                type.trigger(event.getPlayer(), sign.getLines(), event.getClickedBlock().getLocation(), event.getAction() == Action.LEFT_CLICK_BLOCK)
        ) {
            event.setCancelled(true);
        }
    }

    // TODO: Rework
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            EquipmentSlot hand = event.getHand() != null ? event.getHand() : EquipmentSlot.HAND;
            ItemClickActivator.Input itemInput = new ItemClickActivator.Input(event.getPlayer(), event.getItem(), hand);
            platform.getActivators().activate(ItemClickActivator.TYPE, itemInput);
            if (itemInput.isCancelled()) event.setCancelled(true);
        }
        triggerItemWear(event.getPlayer());
        Block block = event.getClickedBlock();
        if (action == Action.PHYSICAL && block != null && Tag.PRESSURE_PLATES.isTagged(block.getType())) {
            platform.getActivators().activate(PlateActivator.TYPE, event);
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND || block == null) return;
        if (!block.isEmpty() && (action == Action.RIGHT_CLICK_BLOCK || action == Action.LEFT_CLICK_BLOCK)) {
            platform.getActivators().activate(BlockClickActivator.TYPE, event);
        }
        if (
                action == Action.RIGHT_CLICK_BLOCK &&
                Tag.BUTTONS.isTagged(block.getType()) &&
                !((Switch) block.getBlockData()).isPowered()
        ) {
            platform.getActivators().activate(ButtonActivator.TYPE, event);
        }
        if (
                (action == Action.RIGHT_CLICK_BLOCK || action == Action.LEFT_CLICK_BLOCK) &&
                block.getType() == Material.LEVER
        ) {
            platform.getActivators().activate(LeverActivator.TYPE, event);
        }
        if (action == Action.RIGHT_CLICK_BLOCK && BlockUtils.isOpenable(block)) {
            platform.getActivators().activate(DoorActivator.TYPE, event);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        Teleporter.startTeleport(event);
        platform.getActivators().activate(CuboidActivator.TYPE, event.getPlayer());
        platform.getMovement().onMove(event.getPlayer(), event.getFrom(), event.getTo());
        Teleporter.stopTeleport(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        platform.getActivators().activate(InventoryClickActivator.TYPE, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        platform.getActivators().activate(DropActivator.TYPE, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFlight(PlayerToggleFlightEvent event) {
        platform.getActivators().activate(FlightActivator.TYPE, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityClick(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        platform.getActivators().activate(EntityClickActivator.TYPE, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        platform.getActivators().activate(BlockBreakActivator.TYPE, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        platform.getActivators().activate(SneakActivator.TYPE, event);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        TemporaryOp.removeOp(event.getPlayer());
        platform.getActivators().activate(QuitActivator.TYPE, event);
        moveListener.removeLocation(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        platform.getActivators().activate(GameModeActivator.TYPE, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onWeatherChange(WeatherChangeEvent event) {
        platform.getActivators().activate(WeatherChangeActivator.TYPE, event);
    }

    private void triggerItemHold(@NotNull Player player) {
        ItemPossessionActivatorBase.Type.trigger(platform, ItemHoldActivator.class, player);
    }

    private void triggerItemWear(@NotNull Player player) {
        ItemPossessionActivatorBase.Type.trigger(platform, ItemWearActivator.class, player);
    }
}
