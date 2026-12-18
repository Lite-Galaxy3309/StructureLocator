package com.minecraftwork.structurelocator;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.StructureSearchResult;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 定位服务:扣经验、调 Paper 的定位 API、处理结果。
 *
 * <p>定位用的是现代 API {@code World#locateNearestStructure(Location, Structure, int, boolean)},
 * 它按「结构」而不是「结构类型」查找,所以能区分变种(村庄的 5 种、矿井的 2 种等)。</p>
 *
 * <p>该调用是<b>同步</b>的,和原版 {@code /locate} 一样会占用主线程,所以放到下一 tick 执行,
 * 让点击事件先处理完再开始搜。搜索半径由 config 的 {@code search-radius-chunks} 控制。</p>
 */
public final class LocateService {

    private final StructureLocatorPlugin plugin;

    /** 冷却结束时间戳。 */
    private final Map<UUID, Long> cooldownUntil = new HashMap<>();

    /** 正在定位中的玩家。 */
    private final Set<UUID> busy = new HashSet<>();

    public LocateService(StructureLocatorPlugin plugin) {
        this.plugin = plugin;
    }

    /* ------------------------------------------------------------------ 世界 */

    /**
     * 找出该维度要用的世界:优先玩家当前所在世界,否则取第一个同环境的世界。
     *
     * @return 找不到返回 {@code null}
     */
    public World resolveWorld(StructureCatalog.Dimension dimension, Player player) {
        World current = player == null ? null : player.getWorld();
        if (current != null && current.getEnvironment() == dimension.environment()) {
            return current;
        }
        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() == dimension.environment()) {
                return world;
            }
        }
        return null;
    }

    public boolean hasWorld(StructureCatalog.Dimension dimension) {
        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() == dimension.environment()) {
                return true;
            }
        }
        return false;
    }

    /* ------------------------------------------------------------------ 状态 */

    public boolean isBusy(Player player) {
        return busy.contains(player.getUniqueId());
    }

    public long cooldownRemainingSeconds(Player player) {
        Long until = cooldownUntil.get(player.getUniqueId());
        if (until == null) {
            return 0L;
        }
        long left = until - System.currentTimeMillis();
        return left <= 0L ? 0L : (left + 999L) / 1000L;
    }

    public void forget(Player player) {
        busy.remove(player.getUniqueId());
        cooldownUntil.remove(player.getUniqueId());
    }

    /* ------------------------------------------------------------------ 主流程 */

    public void locate(Player player, StructureCatalog.Dimension dimension,
                       StructureCatalog.Group group, StructureCatalog.Variant variant) {
        LocatorConfig config = plugin.config();

        if (!player.hasPermission("structurelocator.use")) {
            config.send(player, "no-permission");
            return;
        }
        if (isBusy(player)) {
            config.send(player, "busy");
            return;
        }
        long cooldown = cooldownRemainingSeconds(player);
        if (cooldown > 0L && !player.hasPermission("structurelocator.admin")) {
            config.send(player, "cooldown", "seconds", cooldown);
            return;
        }
        World world = resolveWorld(dimension, player);
        if (world == null) {
            config.send(player, "world-missing");
            return;
        }

        int cost = config.costLevels();
        boolean free = player.hasPermission("structurelocator.free");
        if (!free && cost > 0 && player.getLevel() < cost) {
            config.send(player, "not-enough-levels", "need", cost, "have", player.getLevel());
            return;
        }

        player.closeInventory();

        final boolean charged = !free && cost > 0;
        if (charged) {
            player.setLevel(Math.max(0, player.getLevel() - cost));
            config.send(player, "charged", "cost", cost,
                    "structure", group.displayName() + " · " + variant.displayName());
        }
        if (config.actionBarHint()) {
            player.sendActionBar(Text.color("&7正在定位 &f" + variant.displayName() + "&7……"));
        }

        busy.add(player.getUniqueId());
        Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                if (!player.isOnline()) {
                    if (charged && config.refundOnFailure()) {
                        player.setLevel(player.getLevel() + cost);
                    }
                    return;
                }
                // 关键:搜索原点必须和目标世界同一个世界。
                // 玩家在下界点「主世界村庄」时,player.getLocation() 是下界的坐标,
                // 拿它当主世界的搜索中心会得到莫名其妙的结果(甚至读越界)。
                Location origin = world.equals(player.getWorld())
                        ? player.getLocation()
                        : world.getSpawnLocation();
                StructureSearchResult result = world.locateNearestStructure(
                        origin, variant.structure(),
                        config.searchRadiusChunks(), config.findUnexplored());

                if (result == null || result.getLocation() == null) {
                    if (charged && config.refundOnFailure()) {
                        refund(player, cost);
                    }
                    config.send(player, "not-found",
                            "structure", variant.displayName(),
                            "radius", config.searchRadiusChunks());
                    return;
                }

                Location found = result.getLocation();
                long distance = Math.round(origin.distance(found));
                config.send(player, "found",
                        "structure", variant.displayName(),
                        "x", found.getBlockX(),
                        "y", found.getBlockY(),
                        "z", found.getBlockZ(),
                        "world", world.getName(),
                        "distance", distance);
                if (config.playSounds()) {
                    player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8F, 1.2F);
                }
            } catch (Throwable throwable) {
                plugin.getLogger().warning("定位 " + variant.id() + " 时出错: " + throwable);
                if (charged && config.refundOnFailure()) {
                    refund(player, cost);
                }
                config.send(player, "not-found",
                        "structure", variant.displayName(),
                        "radius", config.searchRadiusChunks());
            } finally {
                busy.remove(player.getUniqueId());
                long cooldownMs = config.cooldownSeconds() * 1000L;
                if (cooldownMs > 0L) {
                    cooldownUntil.put(player.getUniqueId(), System.currentTimeMillis() + cooldownMs);
                }
            }
        });
    }

    private void refund(Player player, int cost) {
        player.setLevel(player.getLevel() + cost);
        plugin.config().send(player, "refunded", "cost", cost);
    }
}
