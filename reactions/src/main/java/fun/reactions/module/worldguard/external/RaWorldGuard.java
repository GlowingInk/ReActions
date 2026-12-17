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

package fun.reactions.module.worldguard.external;

import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.protection.managers.RegionManager;
import fun.reactions.ReActions;
import fun.reactions.model.activators.ActivatorsManager;
import fun.reactions.module.worldguard.activators.RegionActivator;
import fun.reactions.module.worldguard.activators.RegionEnterActivator;
import fun.reactions.module.worldguard.activators.RegionLeaveActivator;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Deprecated
public class RaWorldGuard {

    private static WGBridge bridge = null;
    private static Set<String> regionActivators = null;
    private static int worldguardRecheck;

    public static void init() {
        bridge = new WGBridge();
    }

    public static void setRecheck(int recheck) {
        worldguardRecheck = recheck;
    }

    public static void triggerAllRegions(@NotNull Player player, @Nullable Location from, @NotNull Location to) {
        if (!isConnected()) return;
        Bukkit.getScheduler().runTaskLaterAsynchronously(ReActions.getPlugin(), () -> {
            Set<String> regionsTo = getRegions(to);
            Set<String> regionsFrom = getRegions(from);
            Bukkit.getScheduler().runTask(ReActions.getPlugin(), () -> {
                triggerRegion(player, regionsTo);
                triggerRgEnter(player, regionsTo, regionsFrom);
                triggerRgLeave(player, regionsTo, regionsFrom);
            });
        }, 1);
    }

    private static void triggerRgEnter(Player player, Set<String> regionTo, Set<String> regionFrom) {
        if (regionTo.isEmpty()) return;
        for (String rg : regionTo) {
            if (!regionFrom.contains(rg)) {
                ReActions.getActivators().activate(RegionEnterActivator.TYPE, new RegionActivator.Input(player, rg));
            }
        }
    }

    private static void triggerRgLeave(Player player, Set<String> regionTo, Set<String> regionFrom) {
        if (regionFrom.isEmpty()) return;
        for (String rg : regionFrom) {
            if (!regionTo.contains(rg)) {
                ReActions.getActivators().activate(RegionLeaveActivator.TYPE, new RegionActivator.Input(player, rg));
            }
        }
    }

    private static void triggerRegion(Player player, Set<String> to) {
        if (to.isEmpty()) return;
        for (String region : to) {
            setFutureRegionCheck(player.getName(), region, false);
        }
    }

    private static void setFutureRegionCheck(String playerName, String region, boolean repeat) {
        Player player = Bukkit.getPlayerExact(playerName);
        if (player == null || !player.isOnline() || player.isDead()) return;
        if (!isPlayerInRegion(player, region)) return;
        String rg = "rg-" + region;
        if (!isTimeToRaiseEvent(player, rg, worldguardRecheck, repeat)) return;

        ReActions.getActivators().activate(RegionActivator.TYPE, new RegionActivator.Input(player, region));
        Bukkit.getScheduler().runTaskLater(
                ReActions.getPlugin(),
                () -> setFutureRegionCheck(playerName, region, true),
                20L * worldguardRecheck
        );
    }

    private static boolean isTimeToRaiseEvent(Player p, String id, int seconds, boolean repeat) {
        long curTime = System.currentTimeMillis();
        long prevTime = p.hasMetadata("reactions-rchk-" + id)
                ? p.getMetadata("reactions-rchk-" + id).getFirst().asLong()
                : 0;
        boolean needUpdate = repeat || ((curTime - prevTime) >= (1000L * seconds));
        if (needUpdate) p.setMetadata("reactions-rchk-" + id, new FixedMetadataValue(ReActions.getPlugin(), curTime));
        return needUpdate;
    }

    public static void updateRegionCache() {
        if (bridge == null) return;
        regionActivators = new HashSet<>();
        // TODO Custom ActivatorType
        ActivatorsManager.Search search = ReActions.getActivators().search();
        for (RegionActivator r : search.byType(RegionActivator.class)) {
            regionActivators.add(r.getRegion());
        }
        for (RegionEnterActivator r : search.byType(RegionEnterActivator.class)) {
            regionActivators.add(r.getRegion());
        }
        for (RegionLeaveActivator r : search.byType(RegionLeaveActivator.class)) {
            regionActivators.add(r.getRegion());
        }
    }

    public static Set<String> getRegions(Location loc) {
        Set<String> regions = new HashSet<>();
        for (String rg : regionActivators) {
            if (bridge.isLocationInRegion(loc, rg))
                regions.add(WGBridge.getFullRegionName(rg));
        }
        return regions;
    }

    public static int countPlayersInRegion(String rg) {
        return bridge.countPlayersInRegion(rg);
    }

    public static List<Player> playersInRegion(String rg) {
        return bridge.playersInRegion(rg);
    }

    public static boolean isPlayerInRegion(Player p, String rg) {
        return bridge.isPlayerInRegion(p, rg);
    }

    public static boolean isRegionExists(String rg) {
        return bridge.isRegionExists(rg);
    }

    public static List<Location> getRegionMinMaxLocations(String rg) {
        return bridge.getRegionMinMaxLocations(rg);
    }

    public static boolean isOwner(Player p, String region) {
        return bridge.isOwner(p, region);
    }

    public static boolean isMember(Player p, String region) {
        return bridge.isMember(p, region);
    }

    public static boolean isConnected() {
        return bridge != null && bridge.isConnected();
    }

    public static boolean isFlagInRegion(Player p, String region) {
        return bridge.isFlagInRegion(p, region);
    }

    public static boolean isLocationInRegion(Location loc, String regionName) {
        return bridge.isLocationInRegion(loc, regionName);
    }

    public static LocalPlayer getWrapPlayer(Player player) {
        return bridge.getWrapPlayer(player);
    }

    public static RegionManager getRegionManager(World world) {
        return bridge.getRegionManager(world);
    }
}
