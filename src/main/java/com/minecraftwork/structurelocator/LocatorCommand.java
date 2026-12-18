package com.minecraftwork.structurelocator;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** /slocate 指令:开菜单、直接定位、发放载体、重载。 */
public final class LocatorCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of("menu", "list", "give", "reload", "help");

    private final StructureLocatorPlugin plugin;

    public LocatorCommand(StructureLocatorPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            openMenu(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "help", "?", "帮助" -> help(sender);
            case "menu", "open", "菜单" -> openMenu(sender);
            case "list", "列表", "cats" -> list(sender, args);
            case "give", "发放" -> give(sender, args);
            case "reload", "重载" -> reload(sender);
            default -> direct(sender, args);
        }
        return true;
    }

    /* ------------------------------------------------------------------ 子命令 */

    private void openMenu(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.config().send(sender, "player-only");
            return;
        }
        if (!player.hasPermission("structurelocator.use")) {
            plugin.config().send(player, "no-permission");
            return;
        }
        plugin.menus().openDimensions(player);
    }

    /** /slocate <结构id|组id> [维度] */
    private void direct(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.config().send(sender, "player-only");
            return;
        }
        StructureCatalog.Match match = StructureCatalog.resolve(args[0]);
        if (match == null) {
            plugin.config().sendRaw(sender, "&c找不到结构: &f" + args[0]
                    + " &7(用 &f/slocate list &7查看全部)");
            return;
        }

        StructureCatalog.Dimension dimension = match.group().dimension();
        if (args.length >= 2) {
            StructureCatalog.Dimension parsed = StructureCatalog.Dimension.parse(args[1]);
            if (parsed != null) {
                dimension = parsed;
            }
        }
        plugin.locator().locate(player, dimension, match.group(), match.variant());
    }

    private void list(CommandSender sender, String[] args) {
        StructureCatalog.Dimension filter = args.length >= 2
                ? StructureCatalog.Dimension.parse(args[1]) : null;
        plugin.config().sendRaw(sender, "&8――― &b结构定位目录 &8―――");
        for (StructureCatalog.Dimension dimension : StructureCatalog.Dimension.values()) {
            if (filter != null && filter != dimension) {
                continue;
            }
            List<StructureCatalog.Group> groups = StructureCatalog.byDimension(dimension);
            plugin.config().sendRaw(sender, "&b" + dimension.displayName()
                    + " &7(" + groups.size() + " 种)");
            for (StructureCatalog.Group group : groups) {
                StringBuilder line = new StringBuilder();
                line.append("  &f").append(group.id()).append(" &7").append(group.displayName());
                if (group.hasVariants()) {
                    line.append(" &8[");
                    for (int i = 0; i < group.variants().size(); i++) {
                        if (i > 0) {
                            line.append("&8, ");
                        }
                        line.append("&7").append(group.variants().get(i).id());
                    }
                    line.append("&8]");
                }
                plugin.config().sendRaw(sender, line.toString());
            }
        }
    }

    private void give(CommandSender sender, String[] args) {
        if (!sender.hasPermission("structurelocator.admin")) {
            plugin.config().send(sender, "no-permission");
            return;
        }
        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                plugin.config().sendRaw(sender, "&c找不到在线玩家: &f" + args[1]);
                return;
            }
        } else if (sender instanceof Player self) {
            target = self;
        } else {
            plugin.config().send(sender, "player-only");
            return;
        }
        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Integer.parseInt(args[2]);
            } catch (NumberFormatException ignored) {
                amount = 1;
            }
        }
        plugin.locatorItem().give(target, amount);
        plugin.config().send(sender, "gave", "player", target.getName());
    }

    private void reload(CommandSender sender) {
        if (!sender.hasPermission("structurelocator.admin")) {
            plugin.config().send(sender, "no-permission");
            return;
        }
        plugin.reloadAll();
        plugin.config().send(sender, "reloaded");
    }

    private void help(CommandSender sender) {
        plugin.config().sendRaw(sender, "&8――― &b结构定位器 &8―――");
        plugin.config().sendRaw(sender, "  &f/slocate &7- 打开维度菜单");
        plugin.config().sendRaw(sender, "  &f/slocate <结构id> [维度] &7- 直接定位,如 &fvillage_desert&7");
        plugin.config().sendRaw(sender, "  &f/slocate list [维度] &7- 查看全部结构与变种");
        plugin.config().sendRaw(sender, "  &f/slocate give [玩家] [数量] &7- 发放载体物品");
        plugin.config().sendRaw(sender, "  &f/slocate reload &7- 重载配置");
        plugin.config().sendRaw(sender, "  &7维度可写 &foverworld&7/&fnether&7/&fend&7 或 &f主世界&7/&f下界&7/&f末地");
    }

    /* ------------------------------------------------------------------ 补全 */

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(SUBS);
            for (StructureCatalog.Group group : StructureCatalog.all()) {
                options.add(group.id());
                for (StructureCatalog.Variant variant : group.variants()) {
                    options.add(variant.id());
                }
            }
            return filter(options, args[0]);
        }
        if (args.length == 2) {
            String first = args[0].toLowerCase(Locale.ROOT);
            if (first.equals("list") || first.equals("列表")) {
                List<String> options = new ArrayList<>();
                for (StructureCatalog.Dimension dimension : StructureCatalog.Dimension.values()) {
                    options.add(dimension.id());
                }
                return filter(options, args[1]);
            }
            if (first.equals("give") || first.equals("发放")) {
                List<String> names = new ArrayList<>();
                for (Player online : Bukkit.getOnlinePlayers()) {
                    names.add(online.getName());
                }
                return filter(names, args[1]);
            }
            // 直接定位:第二个参数是维度
            if (StructureCatalog.resolve(args[0]) != null) {
                List<String> options = new ArrayList<>();
                for (StructureCatalog.Dimension dimension : StructureCatalog.Dimension.values()) {
                    options.add(dimension.id());
                }
                return filter(options, args[1]);
            }
        }
        if (args.length == 3 && (args[0].equalsIgnoreCase("give") || args[0].equals("发放"))) {
            return filter(List.of("1", "2", "4", "8", "16", "64"), args[2]);
        }
        return List.of();
    }

    private List<String> filter(List<String> options, String prefix) {
        String lower = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        Set<String> seen = new LinkedHashSet<>();
        List<String> result = new ArrayList<>();
        for (String option : options) {
            if (option != null && option.toLowerCase(Locale.ROOT).startsWith(lower) && seen.add(option)) {
                result.add(option);
            }
        }
        return result;
    }
}
