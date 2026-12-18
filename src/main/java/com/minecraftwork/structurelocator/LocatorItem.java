package com.minecraftwork.structurelocator;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 载体物品:一个带 NBT 标记的时钟,右键打开定位菜单。
 *
 * <p>配方完全由 config.yml 的 {@code recipe:} 段驱动,3x3 版式固定,
 * 每格填 Material 名称,留空表示该格必须为空。</p>
 */
public final class LocatorItem {

    /** 与 config.yml 的 recipe 段一一对应,顺序 = 上排 → 中排 → 下排。 */
    private static final String[] SLOT_KEYS = {
            "a-top-left", "b-top", "c-top-right",
            "d-middle-left", "e-middle", "f-middle-right",
            "g-bottom-left", "h-bottom", "i-bottom-right"
    };

    private static final char[] SLOT_CHARS = {'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i'};

    /** 默认材料,仅在配置整段缺失时兜底。 */
    private static final Material[] FALLBACK = {
            Material.DIAMOND, Material.LODESTONE, Material.DIAMOND,
            Material.AMETHYST_SHARD, Material.CLOCK, Material.AMETHYST_SHARD,
            Material.CHORUS_FRUIT, Material.LODESTONE, Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE
    };

    private final StructureLocatorPlugin plugin;
    private final NamespacedKey itemKey;
    private final NamespacedKey recipeKey;

    public LocatorItem(StructureLocatorPlugin plugin) {
        this.plugin = plugin;
        this.itemKey = new NamespacedKey(plugin, "locator");
        this.recipeKey = new NamespacedKey(plugin, "locator_recipe");
    }

    public NamespacedKey itemKey() {
        return itemKey;
    }

    /* ------------------------------------------------------------------ 造物 */

    public ItemStack create() {
        List<String> lore = new ArrayList<>();
        for (String line : plugin.config().itemLore()) {
            lore.add(Text.replace(line,
                    "cost", plugin.config().costLevels(),
                    "radius", plugin.config().searchRadiusChunks(),
                    "cooldown", plugin.config().cooldownSeconds()));
        }
        ItemStack stack = Text.item(Material.CLOCK, plugin.config().itemName(),
                lore, plugin.config().itemGlow());
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(itemKey, PersistentDataType.BYTE, (byte) 1);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public boolean isLocator(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR || !stack.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return false;
        }
        Byte flag = meta.getPersistentDataContainer().get(itemKey, PersistentDataType.BYTE);
        return flag != null && flag == (byte) 1;
    }

    /** 给玩家一个(或多个),背包满则掉在脚下。 */
    public void give(Player player, int amount) {
        ItemStack stack = create();
        stack.setAmount(Math.max(1, Math.min(64, amount)));
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
        for (ItemStack rest : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rest);
        }
    }

    /* ------------------------------------------------------------------ 配方 */

    public void registerRecipe() {
        unregisterRecipe();
        if (!plugin.config().recipeEnabled()) {
            return;
        }

        Material[] ingredients = new Material[9];
        boolean any = false;
        for (int index = 0; index < 9; index++) {
            String raw = plugin.config().recipeSlot(SLOT_KEYS[index]);
            if (raw == null) {
                ingredients[index] = null;
                continue;
            }
            Material material = Material.matchMaterial(raw);
            if (material == null || !material.isItem()) {
                plugin.getLogger().warning("配方材料无效,该格按留空处理: "
                        + SLOT_KEYS[index] + " = " + raw);
                ingredients[index] = null;
                continue;
            }
            ingredients[index] = material;
            any = true;
        }
        if (!any) {
            // 配置整段没写,用默认版式兜底
            plugin.getLogger().warning("recipe 段没有有效材料,改用默认配方。");
            System.arraycopy(FALLBACK, 0, ingredients, 0, 9);
        }

        String[] shape = new String[3];
        for (int row = 0; row < 3; row++) {
            StringBuilder line = new StringBuilder(3);
            for (int col = 0; col < 3; col++) {
                int index = row * 3 + col;
                line.append(ingredients[index] == null ? ' ' : SLOT_CHARS[index]);
            }
            shape[row] = line.toString();
        }

        ShapedRecipe recipe = new ShapedRecipe(recipeKey, create());
        recipe.shape(shape);
        for (int index = 0; index < 9; index++) {
            if (ingredients[index] != null) {
                recipe.setIngredient(SLOT_CHARS[index], ingredients[index]);
            }
        }
        try {
            Bukkit.addRecipe(recipe);
        } catch (Throwable throwable) {
            plugin.getLogger().warning("注册配方失败: " + throwable);
        }
    }

    public void unregisterRecipe() {
        try {
            Bukkit.removeRecipe(recipeKey);
        } catch (Throwable ignored) {
            // 没注册过就无所谓
        }
    }
}
