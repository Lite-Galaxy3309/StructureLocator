package com.minecraftwork.structurelocator.menu;

import com.minecraftwork.structurelocator.LocatorConfig;
import com.minecraftwork.structurelocator.StructureCatalog;
import com.minecraftwork.structurelocator.StructureLocatorPlugin;
import com.minecraftwork.structurelocator.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * 三级箱子菜单:维度 → 结构 → 变种。
 *
 * <p>列表页固定 54 格,内容区 28 格(10-16 / 19-25 / 28-34 / 37-43),
 * 底排 45 返回、48 上一页、49 消耗说明、50 下一页、53 关闭。</p>
 */
public final class MenuManager {

    private static final int SIZE = 54;
    private static final int[] CONTENT = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int SLOT_BACK = 45;
    private static final int SLOT_PREV = 48;
    private static final int SLOT_INFO = 49;
    private static final int SLOT_NEXT = 50;
    private static final int SLOT_CLOSE = 53;

    private static final int DIM_SIZE = 27;
    private static final int[] DIM_SLOTS = {11, 13, 15};
    private static final int DIM_CLOSE = 22;

    private final StructureLocatorPlugin plugin;

    public MenuManager(StructureLocatorPlugin plugin) {
        this.plugin = plugin;
    }

    private record Entry(ItemStack icon, Runnable action) {
    }

    /* ------------------------------------------------------------------ 一级:维度 */

    public void openDimensions(Player player) {
        LocatorConfig config = plugin.config();
        LocatorHolder holder = new LocatorHolder();
        Inventory inventory = Bukkit.createInventory(holder, DIM_SIZE,
                Text.color(config.guiTitle("dimension-title", "&8结构定位 · 选择维度")));
        holder.attach(inventory);

        ItemStack filler = Text.item(config.guiIcon("filler", Material.GRAY_STAINED_GLASS_PANE),
                "&r", List.of());
        for (int slot = 0; slot < DIM_SIZE; slot++) {
            inventory.setItem(slot, filler);
        }

        inventory.setItem(DIM_CLOSE, Text.item(config.guiIcon("close", Material.BARRIER),
                "&c关闭菜单", List.of("&7点击关闭")));
        holder.action(DIM_CLOSE, player::closeInventory);

        StructureCatalog.Dimension[] dimensions = StructureCatalog.Dimension.values();
        for (int index = 0; index < dimensions.length && index < DIM_SLOTS.length; index++) {
            StructureCatalog.Dimension dimension = dimensions[index];
            int slot = DIM_SLOTS[index];
            List<StructureCatalog.Group> groups = StructureCatalog.byDimension(dimension);
            World world = plugin.locator().resolveWorld(dimension, player);

            List<String> lore = new ArrayList<>();
            lore.add("&7可用结构: &f" + groups.size() + " &7种");
            lore.add("&7变种合计: &f" + countVariants(groups) + " &7个");
            if (world == null) {
                lore.add("");
                lore.add("&c该维度没有已加载的世界");
            } else {
                lore.add("&7目标世界: &f" + world.getName());
                lore.add("");
                lore.add("&e点击选择结构");
            }

            inventory.setItem(slot, Text.item(
                    config.guiIcon(dimension.id(), defaultIcon(dimension)),
                    "&b" + dimension.displayName(), lore));

            if (world == null) {
                holder.action(slot, () -> config.send(player, "world-missing"));
            } else {
                holder.action(slot, () -> openStructures(player, dimension, 0));
            }
        }

        player.openInventory(inventory);
        click(player);
    }

    /* ------------------------------------------------------------------ 二级:结构 */

    public void openStructures(Player player, StructureCatalog.Dimension dimension, int page) {
        List<Entry> entries = new ArrayList<>();
        for (StructureCatalog.Group group : StructureCatalog.byDimension(dimension)) {
            List<String> lore = new ArrayList<>();
            lore.add("&7维度: &f" + dimension.displayName());
            lore.add("&7变种: &f" + group.variants().size() + " &7个");
            for (StructureCatalog.Variant variant : group.variants()) {
                lore.add("&8· &7" + variant.displayName());
            }
            lore.add("");
            lore.add(group.hasVariants() ? "&e点击选择变种" : "&e点击直接定位");

            entries.add(new Entry(
                    Text.item(plugin.config().guiIcon("structure", Material.COMPASS),
                            "&b" + group.displayName(), lore),
                    () -> {
                        if (group.hasVariants()) {
                            openVariants(player, dimension, group, 0);
                        } else {
                            plugin.locator().locate(player, dimension, group, group.only());
                        }
                    }));
        }

        render(player,
                plugin.config().guiTitle("structure-title", "&8结构定位 · 选择结构"),
                entries, page,
                () -> openDimensions(player),
                target -> openStructures(player, dimension, target));
    }

    /* ------------------------------------------------------------------ 三级:变种 */

    public void openVariants(Player player, StructureCatalog.Dimension dimension,
                             StructureCatalog.Group group, int page) {
        List<Entry> entries = new ArrayList<>();
        for (StructureCatalog.Variant variant : group.variants()) {
            List<String> lore = new ArrayList<>();
            lore.add("&7所属结构: &f" + group.displayName());
            lore.add("&7维度: &f" + dimension.displayName());
            lore.add("&7结构 id: &8" + variant.id());
            lore.add("");
            lore.add("&e点击开始定位");

            entries.add(new Entry(
                    Text.item(plugin.config().guiIcon("variant", Material.RECOVERY_COMPASS),
                            "&b" + variant.displayName(), lore),
                    () -> plugin.locator().locate(player, dimension, group, variant)));
        }

        render(player,
                plugin.config().guiTitle("variant-title", "&8结构定位 · 选择变种"),
                entries, page,
                () -> openStructures(player, dimension, 0),
                target -> openVariants(player, dimension, group, target));
    }

    /* ------------------------------------------------------------------ 渲染 */

    private void render(Player player, String title, List<Entry> entries, int page,
                        Runnable back, IntConsumer pageOpener) {
        LocatorConfig config = plugin.config();
        LocatorHolder holder = new LocatorHolder();
        Inventory inventory = Bukkit.createInventory(holder, SIZE, Text.color(title));
        holder.attach(inventory);

        ItemStack filler = Text.item(config.guiIcon("filler", Material.GRAY_STAINED_GLASS_PANE),
                "&r", List.of());
        for (int slot = 0; slot < SIZE; slot++) {
            inventory.setItem(slot, filler);
        }

        int pages = Math.max(1, (entries.size() + CONTENT.length - 1) / CONTENT.length);
        int current = Math.max(0, Math.min(page, pages - 1));
        int start = current * CONTENT.length;

        for (int index = 0; index < CONTENT.length; index++) {
            int dataIndex = start + index;
            if (dataIndex >= entries.size()) {
                break;
            }
            Entry entry = entries.get(dataIndex);
            inventory.setItem(CONTENT[index], entry.icon());
            holder.action(CONTENT[index], entry.action());
        }

        inventory.setItem(SLOT_BACK, Text.item(config.guiIcon("back", Material.ARROW),
                "&e返回", List.of("&7点击返回上一级")));
        holder.action(SLOT_BACK, back);

        inventory.setItem(SLOT_CLOSE, Text.item(config.guiIcon("close", Material.BARRIER),
                "&c关闭菜单", List.of("&7点击关闭")));
        holder.action(SLOT_CLOSE, player::closeInventory);

        inventory.setItem(SLOT_INFO, infoItem(player));
        holder.action(SLOT_INFO, () -> {
        });

        if (pages > 1) {
            if (current > 0) {
                inventory.setItem(SLOT_PREV, Text.item(config.guiIcon("prev", Material.SPECTRAL_ARROW),
                        "&e上一页", List.of("&7第 &f" + (current + 1) + " &7/ &f" + pages + " &7页")));
                int target = current - 1;
                holder.action(SLOT_PREV, () -> pageOpener.accept(target));
            } else {
                inventory.setItem(SLOT_PREV, Text.item(Material.GRAY_STAINED_GLASS_PANE, "&8上一页", List.of()));
            }
            if (current < pages - 1) {
                inventory.setItem(SLOT_NEXT, Text.item(config.guiIcon("next", Material.SPECTRAL_ARROW),
                        "&e下一页", List.of("&7第 &f" + (current + 2) + " &7/ &f" + pages + " &7页")));
                int target = current + 1;
                holder.action(SLOT_NEXT, () -> pageOpener.accept(target));
            } else {
                inventory.setItem(SLOT_NEXT, Text.item(Material.GRAY_STAINED_GLASS_PANE, "&8下一页", List.of()));
            }
        }

        player.openInventory(inventory);
        click(player);
    }

    private ItemStack infoItem(Player player) {
        LocatorConfig config = plugin.config();
        long remaining = plugin.locator().cooldownRemainingSeconds(player);
        List<String> lore = new ArrayList<>();
        lore.add("&7每次定位消耗: &f" + (config.costLevels() == 0 ? "免费" : config.costLevels() + " 级经验"));
        lore.add("&7你当前等级: &f" + player.getLevel());
        lore.add("&7搜索半径: &f" + config.searchRadiusChunks() + " &7区块");
        if (remaining > 0L) {
            lore.add("&7冷却剩余: &c" + remaining + " &7秒");
        } else if (config.cooldownSeconds() > 0) {
            lore.add("&7冷却: &a就绪 &7(每次 " + config.cooldownSeconds() + " 秒)");
        }
        return Text.item(config.guiIcon("exp", Material.EXPERIENCE_BOTTLE), "&e定位消耗", lore);
    }

    /* ------------------------------------------------------------------ 小工具 */

    private static int countVariants(List<StructureCatalog.Group> groups) {
        int total = 0;
        for (StructureCatalog.Group group : groups) {
            total += group.variants().size();
        }
        return total;
    }

    private static Material defaultIcon(StructureCatalog.Dimension dimension) {
        return switch (dimension) {
            case OVERWORLD -> Material.GRASS_BLOCK;
            case NETHER -> Material.NETHERRACK;
            case END -> Material.END_STONE;
        };
    }

    private void click(Player player) {
        if (plugin.config().playSounds()) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HARP, 0.5F, 1.6F);
        }
    }
}
